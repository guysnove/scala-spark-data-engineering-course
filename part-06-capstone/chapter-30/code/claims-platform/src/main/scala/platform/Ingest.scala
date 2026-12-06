package platform

import cloud.{Args, Log, Schemas}
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._

/** Step 1 of the daily platform job: landing -> bronze, for one day, for every source.
  * For each file: fingerprint (SHA-256), validate, decide (LOADED / DUPLICATE / REJECTED), and record the decision in
  * <catalog>.ops.file_log. Then the day's loaded files are read by their source's reader and written to bronze, raw
  * (all text), with lineage: source_system, source_file, file_sha256, load_day, loaded_at.
  * Idempotent: bronze replaces the whole day. Fails the run when a file is rejected, or when the day has no file at all. */
object Ingest {
  def read(spark: SparkSession, d: FileDecision): DataFrame = {
    val r = spark.read.options(d.file.source.options).schema(Schemas.raw)
    (d.file.source.format match { case "csv" => r.csv(d.file.path); case "json" => r.json(d.file.path) })
      .withColumn("source_file", lit(d.file.name)).withColumn("source_system", lit(d.file.source.system)).withColumn("file_sha256", lit(d.sha256))
  }

  def run(spark: SparkSession, cat: String, landing: String, day: String, runId: String): Seq[FileDecision] = {
    import spark.implicits._
    val files = FileTracker.arrivals(spark, landing, day)
    if (files.isEmpty) throw new IllegalArgumentException(s"no input files for $day in $landing/{${Sources.all.map(_.prefix).mkString(",")}}")
    val checked = files.map(f => (f, FileTracker.sha256(spark, f.path), FileTracker.validate(spark, f, Schemas.raw.fieldNames.toSeq)))
    val loaded = spark.table(s"$cat.ops.file_log").filter($"status" === "LOADED").select("file_sha256", "file_name").as[(String, String)].collect().toMap
    val decisions = FileTracker.decide(checked, loaded)
    val toLoad = decisions.filter(_.status == "LOADED")
    val counts = if (toLoad.isEmpty) Map.empty[String, Long] else {
      val raw = toLoad.map(read(spark, _)).reduce(_ unionByName _).withColumn("load_day", lit(day).cast("date")).withColumn("loaded_at", current_timestamp())
      spark.sparkContext.setJobDescription("bronze")
      raw.write.format("delta").mode("overwrite").option("replaceWhere", s"load_day = '$day'").saveAsTable(s"$cat.bronze.claims_raw")
      spark.table(s"$cat.bronze.claims_raw").filter($"load_day" === day).groupBy("source_file").count().as[(String, Long)].collect().toMap
    }
    decisions.map(d => (d.file.name, d.file.path, d.file.source.name, d.file.source.system, day, d.file.size, d.sha256, d.status, d.reason,
        counts.getOrElse(d.file.name, 0L), runId)).toDF("file_name", "path", "source", "system", "day", "size_bytes", "file_sha256", "status", "reason", "rows", "run_id")
      .withColumn("logged_at", current_timestamp()).write.mode("append").saveAsTable(s"$cat.ops.file_log")
    decisions.foreach(d => Log("level" -> (if (d.status == "REJECTED") "ERROR" else "INFO"), "run" -> runId, "event" -> "file", "day" -> day,
      "file" -> d.file.name, "system" -> d.file.source.system, "bytes" -> d.file.size, "sha256" -> d.sha256.take(16), "status" -> d.status,
      "reason" -> d.reason, "rows" -> counts.getOrElse(d.file.name, 0L)))
    val rejected = decisions.filter(_.status == "REJECTED")
    if (rejected.nonEmpty) throw new IllegalStateException(s"${rejected.size} file(s) rejected for $day: " + rejected.map(r => s"${r.file.name} (${r.reason})").mkString("; "))
    if (toLoad.isEmpty) Log("level" -> "WARNING", "run" -> runId, "event" -> "no_new_data", "day" -> day, "detail" -> "every file was a duplicate; bronze unchanged")
    decisions
  }

  def main(argv: Array[String]): Unit = {
    val a = Args.parse(argv); val spark = SparkSession.builder().getOrCreate()
    run(spark, a("catalog"), a("landing"), cloud.Day(a), a.get("run_id").getOrElse("local"))
  }
}
