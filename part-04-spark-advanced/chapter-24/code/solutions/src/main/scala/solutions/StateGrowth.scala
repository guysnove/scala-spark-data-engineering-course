package solutions

import mon.{Common, Monitor}
import org.apache.spark.sql.functions._
import org.apache.spark.sql.streaming.Trigger

/** Independent C: state that never shrinks. De-duplicate the topic by txn_id with dropDuplicates (no watermark: every id
  * is kept forever) and with dropDuplicatesWithinWatermark (ids are forgotten once the watermark passes). */
object StateGrowth {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("state-growth")
    val v = Monitor.parsed(spark).filter(col("reason").isNull)
    for ((label, df) <- Seq("dropDuplicates (no watermark)" -> v.dropDuplicates("txn_id"),
                            "dropDuplicatesWithinWatermark" -> v.withWatermark("event_time", "10 minutes").dropDuplicatesWithinWatermark("txn_id"))) {
      val name = label.takeWhile(_ != ' ')
      val q = df.writeStream.format("noop").option("checkpointLocation", s"checkpoints/growth-$name").option("maxOffsetsPerTrigger", 3000)
        .trigger(Trigger.AvailableNow()).start()
      q.awaitTermination()
      val rows = q.recentProgress.filter(_.numInputRows > 0).map(p => p.stateOperators.head.numRowsTotal)
      println(f"$label%-32s state rows after each batch: ${rows.map(r => f"$r%,d").mkString(" -> ")}")
    }
    spark.stop()
  }
}
