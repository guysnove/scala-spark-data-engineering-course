package solutions

import stream.Common
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._

/** Independent A: how late is late? Walk the valid events in the order they reached Kafka, and measure how far each one's
  * event time is behind the latest event time seen so far: the same "max event time" a watermark is based on. */
object LateReport {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("late-report")
    val arrival = Window.orderBy("kafka_time", "txn_id").rowsBetween(Window.unboundedPreceding, Window.currentRow)
    val v = spark.read.parquet("data/valid")
      .withColumn("max_seen", max("event_time").over(arrival))                    // one window over 13k rows: fine for a report
      .withColumn("behind_s", unix_timestamp(col("max_seen")) - unix_timestamp(col("event_time")))
    println("-- how far behind the latest event time each event arrived (seconds)")
    v.select(count("*").as("events"), expr("percentile(behind_s, 0.5)").as("median"), expr("percentile(behind_s, 0.99)").as("p99"), max("behind_s").as("max")).show()
    println("-- the latest arrivals")
    v.orderBy(desc("behind_s")).select("txn_id", "account_id", "event_time", "max_seen", "behind_s").show(5, truncate = false)
    val late = v.filter(col("behind_s") > 60).count(); val beyond = v.filter(col("behind_s") > 600).count()
    println(f"$late%,d of ${v.count()}%,d valid events arrived more than a minute behind; $beyond%,d more than the 10-minute watermark delay")
    spark.stop()
  }
}
