package solutions

import dq._
import org.apache.spark.sql.functions._

/** Independent A: timeliness. A batch whose newest record is 4 days old must fail the freshness check. */
object LateBatch {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("late-batch", delta = false)
    val c = Contract.load("contracts/claims.v1.json")
    val raw = spark.read.option("primitivesAsString", "true").json("data/incoming/claims_2026-11-01")
      .withColumn("received_at", date_format(to_timestamp(col("received_at")) - expr("INTERVAL 4 DAYS"), "yyyy-MM-dd HH:mm:ss"))
      .withColumn("service_date", date_format(to_date(col("service_date")) - expr("INTERVAL 4 DAYS"), "yyyy-MM-dd"))
    val o = Validator.validate(spark, raw, c, "2026-11-01")
    for ((ch, v, st) <- o.checks if ch.dimension == "timeliness") println(f"${ch.name}: ${ch.metric} = $v%.1f hours -> $st (limit ${ch.failAbove.get}%.0f)")
    spark.stop()
  }
}
