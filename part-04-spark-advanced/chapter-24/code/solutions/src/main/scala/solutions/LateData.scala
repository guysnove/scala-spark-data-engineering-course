package solutions

import mon.{Common, Monitor}
import org.apache.spark.sql.functions._
import org.apache.spark.sql.streaming.Trigger

/** Independent A: the watermark trade-off, measured. The same windowed count over the topic with a 1-minute and a
  * 10-minute watermark. Events behind the watermark are dropped; how many is that, and what does it cost in state? */
object LateData {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("late-data")
    val validCount = spark.read.format("delta").load(s"${Common.lake}/transactions").count()
    for (wm <- Seq("1 minute", "10 minutes")) {
      val name = wm.replace(" ", "")
      val counts = Monitor.parsed(spark).filter(col("reason").isNull)
        .withWatermark("event_time", wm).dropDuplicatesWithinWatermark("txn_id")           // two stateful operators, chained
        .groupBy(window(col("event_time"), "5 minutes")).count()
      val sq = counts.writeStream.format("delta").outputMode("append").option("checkpointLocation", s"checkpoints/late-$name")
        .trigger(Trigger.AvailableNow()).start(s"${Common.lake}/late_$name")
      sq.awaitTermination()
      val peak = sq.recentProgress.flatMap(_.stateOperators.map(_.numRowsTotal)).maxOption.getOrElse(0L)
      val counted = spark.read.format("delta").load(s"${Common.lake}/late_$name").agg(sum("count")).first().getLong(0)
      val dropped = sq.recentProgress.flatMap(_.stateOperators.map(_.numRowsDroppedByWatermark)).sum
      println(f"watermark $wm%-10s: counted $counted%,6d in closed windows; $dropped%,d rows dropped as too late; peak state rows $peak%,d")
    }
    println(f"(valid, de-duplicated transactions in the table: $validCount%,d; windows still open are not yet counted)")
    spark.stop()
  }
}
