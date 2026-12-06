package cloud

import org.apache.spark.sql.{AnalysisException, DataFrame, SparkSession}
import org.apache.spark.sql.functions._

/** The Chapter 25 claims pipeline, deployed: the same Transform functions (copied unchanged), new edges.
  *  input:  CSV files in ADLS Gen2 (abfss://landing@.../claims/claims_<day>*.csv), read through a Unity Catalog external location
  *  output: Unity Catalog tables  <catalog>.bronze.claims_raw · .silver.claims · .silver.claims_quarantine · .gold.member_month
  *          and a run log         <catalog>.ops.run_log
  * The catalog is a parameter (claims_dev or claims_prod): one JAR, two environments.
  * Every table write is idempotent: bronze and quarantine replace the day's rows, silver MERGEs, gold is recomputed. */
object CloudPipeline {
  final case class Result(read: Long, valid: Long, quarantined: Long, silverRows: Long, goldRows: Long, ms: Map[String, Long])

  def run(spark: SparkSession, catalog: String, landing: String, day: String, asOf: String, runId: String): Result = {
    val ms = scala.collection.mutable.LinkedHashMap[String, Long]()
    def timed[T](name: String)(f: => T): T = {       // Chapter 29: the step's name labels every Spark stage it causes
      spark.sparkContext.setJobDescription(name)
      val t0 = System.nanoTime(); val r = f; ms(name) = (System.nanoTime() - t0) / 1000000; r }
    val t = (s: String) => s"$catalog.$s"

    val pattern = s"$landing/claims_$day*.csv"
    val raw = try spark.read.option("header", "true").schema(Schemas.raw).csv(pattern)
        .withColumn("source_file", element_at(split(input_file_name(), "/"), -1))
      catch { case e: AnalysisException if e.getMessage.contains("PATH_NOT_FOUND") =>
        throw new IllegalArgumentException(s"no input files for $day: $pattern") }
    Log("run" -> runId, "event" -> "start", "catalog" -> catalog, "day" -> day, "input" -> pattern)

    timed("bronze") {
      raw.withColumn("load_day", lit(day).cast("date")).withColumn("loaded_at", current_timestamp())
        .write.format("delta").mode("overwrite").option("replaceWhere", s"load_day = '$day'").saveAsTable(t("bronze.claims_raw"))
    }
    val checked = timed("validate")(Transform.validate(Transform.parse(spark.table(t("bronze.claims_raw")).filter(col("load_day") === day)), asOf).cache())
    val read = timed("count")(checked.count())
    val bad = checked.filter(size(col("issues")) > 0)
    val good = Transform.toSilver(Transform.latest(checked.filter(size(col("issues")) === 0)))
    timed("quarantine") {
      bad.withColumn("load_day", lit(day).cast("date"))
        .write.format("delta").mode("overwrite").option("replaceWhere", s"load_day = '$day'").saveAsTable(t("silver.claims_quarantine"))
    }
    val quarantined = spark.table(t("silver.claims_quarantine")).filter(col("load_day") === day).count()

    timed("merge") {
      spark.sql(s"CREATE TABLE IF NOT EXISTS ${t("silver.claims")} (${Schemas.silver.toDDL}) USING DELTA")
      good.createOrReplaceTempView("incoming")
      spark.sql(s"""MERGE INTO ${t("silver.claims")} AS t USING incoming AS s ON t.claim_id = s.claim_id
                   |WHEN MATCHED AND (s.version > t.version OR (s.version = t.version AND s.updated_at > t.updated_at)) THEN UPDATE SET *
                   |WHEN NOT MATCHED THEN INSERT *""".stripMargin)
    }
    timed("gold") { Replace(Transform.gold(spark.table(t("silver.claims"))), t("gold.member_month")) }
    val r = Result(read, read - quarantined, quarantined, spark.table(t("silver.claims")).count(), spark.table(t("gold.member_month")).count(), ms.toMap)
    checked.unpersist()
    require(r.valid + r.quarantined == r.read, s"reconciliation failed: ${r.valid} + ${r.quarantined} != ${r.read}")
    r
  }

  def main(argv: Array[String]): Unit = {
    val a = Args.parse(argv)
    val spark = SparkSession.builder().getOrCreate()             // on Databricks: the cluster's session. No master, no config here.
    val runId = a.get("run_id").getOrElse(s"local-${System.currentTimeMillis()}")
    val t0 = System.currentTimeMillis()
    val metrics = new obs.StageMetrics; spark.sparkContext.addSparkListener(metrics)     // Chapter 29: execution metrics, kept
    def keepMetrics(): Unit = {
      metrics.awaitQuiet(); import spark.implicits._
      metrics.rows.toDF(obs.StageMetrics.columns: _*).withColumn("run_id", lit(runId)).withColumn("day", lit(a("day"))).withColumn("recorded_at", current_timestamp())
        .write.mode("append").saveAsTable(s"${a("catalog")}.ops.stage_metrics")
    }
    val r = try run(spark, a("catalog"), a("landing"), a("day"), a("as_of"), runId) catch { case e: Throwable =>
      Log("level" -> "ERROR", "run" -> runId, "event" -> "failed", "day" -> a("day"), "error" -> e.getClass.getSimpleName,
        "message" -> String.valueOf(e.getMessage).take(300), "after_ms" -> (System.currentTimeMillis() - t0))
      spark.sparkContext.setJobDescription("metrics"); try keepMetrics() catch { case _: Throwable => }
      throw e }
    val total = System.currentTimeMillis() - t0
    spark.sparkContext.setJobDescription("metrics"); keepMetrics()
    metrics.byPhase.foreach { case (p, stages, runMs, shuffle, spill, input) =>
      Log("run" -> runId, "event" -> "phase_metrics", "phase" -> p, "stages" -> stages, "executor_run_ms" -> runMs,
        "shuffle_write_bytes" -> shuffle, "spill_disk_bytes" -> spill, "input_bytes" -> input) }
    Log(Seq("run" -> runId, "event" -> "done", "catalog" -> a("catalog"), "day" -> a("day"), "read" -> r.read, "valid" -> r.valid,
      "quarantined" -> r.quarantined, "silver_rows" -> r.silverRows, "gold_rows" -> r.goldRows, "total_ms" -> total) ++ r.ms.toSeq.map { case (k, v) => s"${k}_ms" -> v }: _*)
    import spark.implicits._
    Seq((runId, a("day"), r.read, r.valid, r.quarantined, r.silverRows, r.goldRows, total, r.ms.map { case (k, v) => s"$k=$v" }.mkString(" "), spark.version))
      .toDF("run_id", "day", "read", "valid", "quarantined", "silver_rows", "gold_rows", "total_ms", "phase_ms", "spark_version")
      .withColumn("finished_at", current_timestamp())
      .write.format("delta").mode("append").saveAsTable(s"${a("catalog")}.ops.run_log")
  }
}
