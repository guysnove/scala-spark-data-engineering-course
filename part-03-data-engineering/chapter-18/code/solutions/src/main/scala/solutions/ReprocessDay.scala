package solutions

import cdc._

/** Independent C: reprocess an old batch from scratch. Forget that 2 Nov was applied, run it again, and show that the
  * current and history tables don't change: the lsn guard and the (claim_id, lsn) key make it idempotent. */
object ReprocessDay {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("reprocess-day")
    def counts() = spark.sql("SELECT (SELECT count(*) FROM silver.claims_current) AS current_rows, (SELECT count(*) FROM silver.claims_history) AS history_rows, " +
      "(SELECT sum(amount) FROM silver.claims_current WHERE NOT is_deleted) AS live_amount").first()
    val before = counts(); println(s"before: $before")
    spark.sql("DELETE FROM ops.applied_events WHERE batch = '2026-11-02'")
    ClaimsCdc.process(spark, "2026-11-02", crash = false)
    val after = counts(); println(s"after:  $after  -> ${if (before == after) "unchanged" else "CHANGED"}")
    spark.stop()
  }
}
