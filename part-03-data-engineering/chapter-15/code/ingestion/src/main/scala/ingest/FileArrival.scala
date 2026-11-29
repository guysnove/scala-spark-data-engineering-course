package ingest

import java.nio.file.{Files, Paths, StandardCopyOption}
import org.apache.spark.sql.streaming.Trigger

/** Streaming ingestion of arriving files: Structured Streaming remembers which files it has processed (in a checkpoint).
  * trigger(AvailableNow) processes everything new, then stops: run it on a schedule, or keep a stream running. */
object FileArrival {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("file-arrival")
    val inbox = "data/inbox"; val schema = "order_id STRING, order_ts TIMESTAMP, customer_id STRING, product_id STRING, qty INT, unit_price DECIMAL(10,2)"
    if (args.headOption.contains("reset")) {
      Seq(inbox, "checkpoints/arrivals").foreach(d => if (Files.exists(Paths.get(d))) scala.reflect.io.Directory(new java.io.File(d)).deleteRecursively())
      spark.sql("DROP TABLE IF EXISTS bronze.order_arrivals"); spark.sql("CREATE DATABASE IF NOT EXISTS bronze")
      Files.createDirectories(Paths.get(inbox))
    }
    // a "delivery": the next order file arrives in the inbox (copied in with an atomic rename, as uploaders should)
    val next = Seq("orders_2026-11-01.csv", "orders_2026-11-05.csv").find(f => !Files.exists(Paths.get(inbox, f)))
    next.foreach { f => Files.copy(Paths.get("data/landing/orders", f), Paths.get(inbox, f + ".tmp")); Files.move(Paths.get(inbox, f + ".tmp"), Paths.get(inbox, f), StandardCopyOption.ATOMIC_MOVE)
      println(s"arrived: $f") }
    val q = spark.readStream.schema(schema).option("header", "true").option("pathGlobFilter", "*.csv").csv(inbox)
      .withColumn("_source_file", org.apache.spark.sql.functions.col("_metadata.file_name"))
      .writeStream.format("delta").option("checkpointLocation", "checkpoints/arrivals").trigger(Trigger.AvailableNow()).toTable("bronze.order_arrivals")
    q.awaitTermination()
    val p = q.lastProgress
    println(s"this run: batch ${p.batchId}, ${p.numInputRows} new rows")
    spark.sql("SELECT _source_file, count(*) AS rows FROM bronze.order_arrivals GROUP BY 1 ORDER BY 1").show(false)
    spark.stop()
  }
}
