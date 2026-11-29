package solutions

import stream.{Common, Pipeline}
import org.apache.spark.sql.DataFrame
import org.apache.spark.sql.functions._
import org.apache.spark.sql.streaming.Trigger

/** Independent C: sliding windows. Transactions per account in 10-minute windows that start every 5 minutes, so each
  * event counts in two windows. Update mode, printed per micro-batch: the busiest accounts in each window so far. */
object Sliding {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("sliding")
    val valid = Pipeline.validated(spark).filter(col("reason").isNull)
    val counts = valid.withWatermark("event_time", "10 minutes")
      .groupBy(window(col("event_time"), "10 minutes", "5 minutes").as("w"), col("account_id"))
      .agg(count("*").as("n"), sum("amount").as("spend"))
    def top(df: DataFrame, batch: Long): Unit = {
      val rows = df.select(date_format(col("w.start"), "HH:mm").as("from"), date_format(col("w.end"), "HH:mm").as("to"), col("account_id"), col("n"), col("spend"))
        .orderBy(desc("n"), col("account_id")).limit(3).collect()
      println(s"batch $batch: ${df.count()} (window, account) rows updated; busiest: " + rows.map(r => s"${r(0)}-${r(1)} ${r(2)} n=${r(3)}").mkString(" | "))
    }
    val q = counts.writeStream.outputMode("update").foreachBatch(top _)
      .option("checkpointLocation", "checkpoints/sliding").trigger(Trigger.AvailableNow()).start()
    q.awaitTermination(); spark.stop()
  }
}
