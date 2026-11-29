package solutions

import io.delta.tables.DeltaTable
import mon.{Alert, Common}
import org.apache.spark.sql.functions._

/** Independent B: why idempotent sinks? A micro-batch is written, the job dies before committing, and the batch is
  * written again on restart. Simulated here by writing the same batch twice: with a plain append, and with a MERGE. */
object Idempotency {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("idempotency")
    val batch = spark.read.format("delta").load(s"${Common.lake}/alerts").limit(10)      // ten real alerts, as one "batch"
    for ((label, path) <- Seq("append" -> s"${Common.lake}/demo_append", "merge" -> s"${Common.lake}/demo_merge")) {
      batch.limit(0).write.format("delta").mode("overwrite").save(path)
      for (attempt <- 1 to 2) {                                                          // the original run, and the replay
        if (label == "append") batch.write.format("delta").mode("append").save(path)
        else DeltaTable.forPath(spark, path).as("t").merge(batch.as("s"), "t.alert_id = s.alert_id").whenNotMatched().insertAll().execute()
        val t = spark.read.format("delta").load(path)
        println(f"$label%-6s after write $attempt: ${t.count()}%2d rows, ${t.select("alert_id").distinct().count()}%2d distinct alerts")
      }
    }
    spark.stop()
  }
}
