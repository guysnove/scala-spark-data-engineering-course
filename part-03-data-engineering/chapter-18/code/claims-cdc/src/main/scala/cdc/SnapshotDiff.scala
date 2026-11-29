package cdc

import org.apache.spark.sql.functions._

/** Without a change feed: compare two full snapshots to find inserts, updates and deletes. And what a high-watermark
  * query would see instead. */
object SnapshotDiff {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("snapshot-diff", delta = false)
    def snap(d: String) = spark.read.option("header", "true").csv(s"data/snapshots/claims_$d.csv")
      .withColumn("_hash", sha2(concat_ws("|", col("member_id"), col("provider_id"), col("status"), col("amount")), 256))
    val (a, b) = (snap("2026-11-01"), snap("2026-11-02"))
    val diff = a.select(col("claim_id"), col("_hash").as("old")).join(b.select(col("claim_id"), col("_hash").as("new")), Seq("claim_id"), "full_outer")
      .withColumn("change", when(col("old").isNull, "INSERT").when(col("new").isNull, "DELETE").when(col("old") =!= col("new"), "UPDATE").otherwise("unchanged"))
    println(f"snapshots: 1 Nov ${a.count()}%,d claims, 2 Nov ${b.count()}%,d claims")
    diff.groupBy("change").count().orderBy("change").show(false)
    val events = spark.read.json("data/cdc/day=2026-11-02").dropDuplicates("lsn")
    println(f"the change feed for 2 Nov (file of 2 Nov, de-duplicated): ${events.count()}%,d events")
    events.groupBy("op").count().orderBy("op").show(false)
    println("a snapshot diff needs both full copies and a full comparison every day, and sees only the end-of-day state;")
    println("a watermark on updated_at would also miss every DELETE (a deleted row has no timestamp left to compare).")
    spark.stop()
  }
}
