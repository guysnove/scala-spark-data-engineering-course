package solutions

import cdc._
import org.apache.spark.sql.functions._

/** Guided 4: point-in-time queries from SCD 2 history. The claims as they were at the end of each day must equal the
  * source system's snapshot of that day, including days whose late changes arrived only later. */
object PointInTime {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("point-in-time")
    val h = spark.table("silver.claims_history")
    for (d <- 1 to 5; day = f"2026-11-$d%02d") {
      val asOf = s"${day} 23:59:59"
      val state = h.filter(col("valid_from") <= lit(asOf).cast("timestamp") && (col("valid_to").isNull || col("valid_to") > lit(asOf).cast("timestamp")) && !col("is_deleted"))
        .select("claim_id", "status", "amount")
      val snap = spark.read.option("header", "true").csv(s"data/snapshots/claims_$day.csv").select(col("claim_id"), col("status"), col("amount").cast("decimal(12,2)").as("amount"))
      println(f"as of $asOf: history ${state.count()}%,d claims, snapshot ${snap.count()}%,d; differences ${state.exceptAll(snap).count()} / ${snap.exceptAll(state).count()}")
    }
    spark.stop()
  }
}
