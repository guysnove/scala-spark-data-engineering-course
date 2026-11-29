package cdc

import org.apache.spark.sql.functions._

/** Testing an incremental pipeline against the simplest possible truth: recompute everything from all the events, in one
  * go, and compare with what five incremental batches built. */
object Verify {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("verify")
    val all = Cdc.dedupe(spark.table("bronze.cdc_events"))
    val events = all.join(Cdc.completeTxns(all), Seq("txn_id"))
    val full = Common.time("full recompute: latest change per claim") { val f = Cdc.latestPerClaim(events).withColumn("is_deleted", col("op") === "d").cache(); f.count(); f }
    val cols = Seq("claim_id", "lsn", "status", "amount", "is_deleted")
    val cur = spark.table("silver.claims_current")
    println(f"current: incremental ${cur.count()}%,d rows, full recompute ${full.count()}%,d rows; " +
      s"differences ${cur.select(cols.map(col): _*).exceptAll(full.select(cols.map(col): _*)).count()} / ${full.select(cols.map(col): _*).exceptAll(cur.select(cols.map(col): _*)).count()}")
    val hv = Cdc.versions(events); val hcols = Seq("claim_id", "lsn", "valid_from", "valid_to", "is_current")
    val hist = spark.table("silver.claims_history")
    println(f"history: incremental ${hist.count()}%,d versions, full recompute ${hv.count()}%,d; " +
      s"differences ${hist.select(hcols.map(col): _*).exceptAll(hv.select(hcols.map(col): _*)).count()} / ${hv.select(hcols.map(col): _*).exceptAll(hist.select(hcols.map(col): _*)).count()}")
    println("-- the batches (ops.cdc_batches)")
    spark.sql("SELECT batch, events_in_file, duplicates, applied, held, late, current_inserted, current_updated, history_inserted, history_updated FROM ops.cdc_batches ORDER BY finished_at").show(false)
    spark.stop()
  }
}
