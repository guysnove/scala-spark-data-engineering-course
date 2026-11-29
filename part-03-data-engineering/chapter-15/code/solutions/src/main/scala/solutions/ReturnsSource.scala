package solutions

import ingest._
import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

/** Guided 4: plug a new source into the framework: gzip-compressed JSON returns. The framework does the rest. */
case class ReturnsFiles(dir: String) extends IngestSource {
  val name = "returns"
  def extract(spark: SparkSession, runId: String, wm: Option[String]): Extract = {
    import spark.implicits._
    val files = new java.io.File(dir).listFiles().map(_.getPath).filterNot(Framework.ingestedFiles(spark, name)).sorted.toSeq
    val noRejects = Seq.empty[(String, String, String)].toDF("reason", "raw", "source_file")
    if (files.isEmpty) return Extract(spark.emptyDataFrame, noRejects, 0, Nil, None, Seq("no new files"))
    val df = spark.read.schema("return_id STRING, order_id STRING, reason STRING, amount DECIMAL(10,2), _corrupt STRING")
      .option("columnNameOfCorruptRecord", "_corrupt").json(files: _*).withColumn("_source_file", col("_metadata.file_name")).cache()
    Extract(df.filter(col("_corrupt").isNull).drop("_corrupt"),
      df.filter(col("_corrupt").isNotNull).select(lit("unparseable JSON").as("reason"), col("_corrupt").as("raw"), col("_source_file").as("source_file")), df.count(), files)
  }
}

object ReturnsSource {
  def main(args: Array[String]): Unit = {
    // the sample input: 300 returns as gzip-compressed JSON lines, one of them broken
    val dir = "data/landing/returns"; new java.io.File(dir).mkdirs()
    val w = new java.io.PrintWriter(new java.util.zip.GZIPOutputStream(new java.io.FileOutputStream(s"$dir/returns_2026-11-06.json.gz")))
    (1 to 300).foreach(i => w.println(s"""{"return_id":"R$i","order_id":"O01${f"$i%05d"}","reason":"${Seq("damaged", "wrong item", "changed mind")(i % 3)}","amount":${i % 50 + 5}.99}"""))
    w.println("""{"return_id":"R301","order_id": oops"""); w.close()
    val spark = Common.session("returns-source"); Framework.setup(spark)
    val runId = "run-returns-" + System.currentTimeMillis() / 1000
    Framework.run(spark, ReturnsFiles(dir), runId)
    Framework.run(spark, ReturnsFiles(dir), runId + "b")                // again: the file was already ingested
    spark.sql("SELECT source, status, rows_read, rows_written, rows_rejected, files FROM ops.ingestion_audit WHERE source = 'returns' ORDER BY started_at").show(false)
    spark.stop()
  }
}
