package solutions

import cdc._

/** Independent B: what history makes possible. How long do claims take from submission to payment or denial? */
object StatusDurations {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("status-durations")
    spark.sql("""WITH firsts AS (
                |  SELECT claim_id, min_by(valid_from, lsn) FILTER (WHERE status = 'SUBMITTED') AS submitted,
                |         min(valid_from) FILTER (WHERE status IN ('PAID', 'DENIED')) AS decided, max_by(status, lsn) AS final_status
                |  FROM silver.claims_history GROUP BY claim_id)
                |SELECT final_status, count(*) AS claims, round(avg((unix_timestamp(decided) - unix_timestamp(submitted)) / 86400), 2) AS avg_days
                |FROM firsts WHERE decided IS NOT NULL AND submitted IS NOT NULL GROUP BY final_status ORDER BY final_status""".stripMargin).show(false)
    spark.sql("SELECT count(DISTINCT claim_id) AS claims_with_history, count(*) AS versions, round(count(*) / count(DISTINCT claim_id), 2) AS versions_per_claim FROM silver.claims_history").show(false)
    spark.stop()
  }
}
