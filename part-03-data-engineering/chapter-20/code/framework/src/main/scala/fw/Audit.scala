package fw

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

/** The framework's operational tables, in the environment's ops database:
  *   fw_runs        one row per dataset per run: status, counts, reconciliation, seconds, error
  *   fw_files       file manifest: which files each dataset has loaded (committed only after a successful write)
  *   fw_watermarks  high watermark per dataset (committed only after a successful write)
  *   quarantine.<dataset>  rejected rows, with the rules they broke */
object Audit {
  def ops(ctx: RunContext, t: String) = s"${ctx.env.db("ops")}.$t"

  def filesDone(spark: SparkSession, ctx: RunContext, dataset: String): Set[String] =
    if (!spark.catalog.tableExists(ops(ctx, "fw_files"))) Set.empty
    else spark.table(ops(ctx, "fw_files")).filter(col("dataset") === dataset).select("file").collect().map(_.getString(0)).toSet

  def watermark(spark: SparkSession, ctx: RunContext, dataset: String): Option[String] =
    if (!spark.catalog.tableExists(ops(ctx, "fw_watermarks"))) None
    else spark.table(ops(ctx, "fw_watermarks")).filter(col("dataset") === dataset).orderBy(desc("committed_at")).select("value").head(1).headOption.map(_.getString(0))

  /** Progress is committed last: if anything before fails, the next run reads the same input again. */
  def commit(spark: SparkSession, ctx: RunContext, dataset: String, r: ReadResult): Unit = {
    import spark.implicits._
    if (r.files.nonEmpty) r.files.map(f => (dataset, f, ctx.runId)).toDF("dataset", "file", "run_id").withColumn("committed_at", current_timestamp())
      .write.format("delta").mode("append").saveAsTable(ops(ctx, "fw_files"))
    r.watermark.foreach(w => Seq((dataset, w, ctx.runId)).toDF("dataset", "value", "run_id").withColumn("committed_at", current_timestamp())
      .write.format("delta").mode("append").saveAsTable(ops(ctx, "fw_watermarks")))
  }

  def record(spark: SparkSession, ctx: RunContext, m: Metrics): Unit = {
    import spark.implicits._
    Seq(m).toDF().withColumn("run_id", lit(ctx.runId)).withColumn("environment", lit(ctx.env.name)).withColumn("finished_at", current_timestamp())
      .write.format("delta").mode("append").option("mergeSchema", "true").saveAsTable(ops(ctx, "fw_runs"))
  }
}

/** Observability: one structured (JSON) log event per stage, to the console and to logs/<run_id>.jsonl. */
object Log {
  def event(ctx: RunContext, dataset: String, stage: String, fields: (String, Any)*): Unit = {
    def q(v: Any) = v match { case n: Number => n.toString; case b: Boolean => b.toString; case s => "\"" + String.valueOf(s).replace("\"", "'") + "\"" }
    val line = (Seq("run" -> ctx.runId, "dataset" -> dataset, "stage" -> stage) ++ fields).map { case (k, v) => s"\"$k\":${q(v)}" }.mkString("{", ",", "}")
    println(line)
    val f = new java.io.File(s"logs/${ctx.runId}.jsonl"); f.getParentFile.mkdirs()
    java.nio.file.Files.writeString(f.toPath, line + "\n", java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND)
  }
}
