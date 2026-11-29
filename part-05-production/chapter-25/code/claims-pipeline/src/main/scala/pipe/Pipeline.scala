package pipe

import io.delta.tables.DeltaTable
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._

/** Structured logging: one JSON object per event, to logs/pipeline.jsonl and the console. Machines can search it;
  * people can read it. Every line carries the run id, so one run's story can be pulled out of the file. */
object Log {
  def apply(run: String, event: String, fields: (String, Any)*): Unit = {
    def v(x: Any) = x match { case n: Number => n.toString; case b: Boolean => b.toString; case s => "\"" + String.valueOf(s).replace("\"", "'") + "\"" }
    val line = (Seq("run" -> run, "event" -> event) ++ fields).map { case (k, x) => "\"" + k + "\":" + v(x) }.mkString("{", ",", "}")
    new java.io.File("logs").mkdirs()
    val w = new java.io.FileWriter("logs/pipeline.jsonl", true); w.write(line + "\n"); w.close()
    println(line)
  }
}

/** The pipeline: one day's files -> bronze (append, as received) -> silver (validated, latest version, MERGE)
  * -> quarantine (rows that break rules) -> gold (recomputed). Re-running a day changes nothing (idempotent). */
object Pipeline {
  case class Result(read: Long, valid: Long, quarantined: Long, silverRows: Long, goldRows: Long)

  def run(spark: SparkSession, input: String, lake: String, day: String, asOf: String): Result = {
    val runId = s"$day-${System.currentTimeMillis() % 100000}"
    val files = new java.io.File(input).listFiles().filter(_.getName.contains(day)).map(_.getPath).sorted
    require(files.nonEmpty, s"no input files for $day in $input")
    Log(runId, "start", "day" -> day, "files" -> files.length)
    val raw = spark.read.option("header", "true").schema(Schemas.raw).csv(files: _*)
      .withColumn("source_file", element_at(split(input_file_name(), "/"), -1))
    raw.withColumn("loaded_at", current_timestamp()).write.format("delta").mode("append").save(s"$lake/bronze")
    val checked = Transform.validate(Transform.parse(raw), asOf).cache()
    val read = checked.count()
    val bad = checked.filter(size(col("issues")) > 0)
    val good = Transform.toSilver(Transform.latest(checked.filter(size(col("issues")) === 0)))
    val quarantined = bad.count(); val valid = read - quarantined
    bad.withColumn("run", lit(runId)).write.format("delta").mode("append").save(s"$lake/quarantine")
    if (!DeltaTable.isDeltaTable(spark, s"$lake/silver"))
      spark.createDataFrame(spark.sparkContext.emptyRDD[org.apache.spark.sql.Row], Schemas.silver).write.format("delta").save(s"$lake/silver")
    DeltaTable.forPath(spark, s"$lake/silver").as("t").merge(good.as("s"), "t.claim_id = s.claim_id")
      .whenMatched("s.version > t.version OR (s.version = t.version AND s.updated_at > t.updated_at)").updateAll()
      .whenNotMatched().insertAll().execute()
    val silver = spark.read.format("delta").load(s"$lake/silver")
    Transform.gold(silver).write.format("delta").mode("overwrite").save(s"$lake/gold")
    val r = Result(read, valid, quarantined, silver.count(), spark.read.format("delta").load(s"$lake/gold").count())
    checked.unpersist()
    Log(runId, "done", "read" -> r.read, "valid" -> r.valid, "quarantined" -> r.quarantined, "silver_rows" -> r.silverRows, "gold_rows" -> r.goldRows)
    r
  }

  def session(name: String): SparkSession = {
    val s = SparkSession.builder().appName(name).master("local[2]")
      .config("spark.sql.extensions", "io.delta.sql.DeltaSparkSessionExtension")
      .config("spark.sql.catalog.spark_catalog", "org.apache.spark.sql.delta.catalog.DeltaCatalog")
      .config("spark.sql.shuffle.partitions", "4").config("spark.sql.session.timeZone", "UTC")
      .config("spark.ui.enabled", "false").getOrCreate()
    s.sparkContext.setLogLevel("ERROR"); s
  }

  def main(args: Array[String]): Unit = {
    val Array(input, lake, day, asOf) = args
    val spark = session("claims-pipeline"); run(spark, input, lake, day, asOf); spark.stop()
  }
}
