package stream

import java.sql.Timestamp
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.execution.streaming.runtime.MemoryStream   // a test source (internal API in Spark 4.2)
import org.apache.spark.sql.functions._
import org.apache.spark.sql.streaming.OutputMode

/** Event time, watermarks and output modes, made deterministic: a MemoryStream (a test source we feed by hand) with
  * four batches, and one windowed aggregation written in each output mode. foreachBatch prints exactly what each
  * mode emits for each micro-batch. */
object Modes {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("modes"); import spark.implicits._
    implicit val ctx = spark.sqlContext
    val input = MemoryStream[(String, Timestamp, Int)]
    val agg = input.toDF().toDF("category", "event_time", "amount")
      .withWatermark("event_time", "10 minutes")                                  // accept events up to 10 minutes late
      .groupBy(window(col("event_time"), "5 minutes").as("w"), col("category"))
      .agg(count("*").as("n"), sum("amount").as("total"))
      .select(date_format(col("w.start"), "HH:mm").as("window"), col("category"), col("n"), col("total"))
    val emitted = scala.collection.mutable.LinkedHashMap("append" -> Seq[String](), "update" -> Seq[String](), "complete" -> Seq[String]())
    def show(mode: String)(df: DataFrame, batch: Long): Unit = {        // called by each query, on its own thread
      val rows = df.orderBy("window", "category").collect().map(r => s"${r(0)} ${r(1)} n=${r(2)} total=${r(3)}")
      emitted.synchronized { emitted(mode) = emitted(mode) ++ rows }
    }
    val qs = Seq(OutputMode.Append(), OutputMode.Update(), OutputMode.Complete()).map { m =>
      val name = m.toString.toLowerCase
      agg.writeStream.outputMode(m).foreachBatch(show(name) _).start()
    }
    def t(hhmm: String) = Timestamp.valueOf(s"2026-11-29 $hhmm:00")
    val batches = Seq(
      "events 10:01 and 10:03 (window 10:00)" -> Seq(("food", t("10:01"), 10), ("food", t("10:03"), 20)),
      "event 10:07, and a late 10:02 (within 10 min)" -> Seq(("food", t("10:07"), 5), ("food", t("10:02"), 1)),
      "event 10:21: watermark moves to 10:11, closing window 10:00" -> Seq(("food", t("10:21"), 7)),
      "a very late 10:04, 17 minutes behind the latest event" -> Seq(("food", t("10:04"), 100)))
    for ((label, rows) <- batches) {
      println(s"-- add: $label")
      input.addData(rows); qs.foreach(_.processAllAvailable())
      for ((mode, out) <- emitted) println(f"  $mode%-8s emitted: ${if (out.isEmpty) "(nothing)" else out.mkString(" | ")}")
      emitted.keys.foreach(k => emitted(k) = Seq())
      println(s"  watermark now: ${qs.head.lastProgress.eventTime.get("watermark").replace("T", " ").take(16)}")
    }
    qs.foreach(_.stop()); spark.stop()
  }
}
