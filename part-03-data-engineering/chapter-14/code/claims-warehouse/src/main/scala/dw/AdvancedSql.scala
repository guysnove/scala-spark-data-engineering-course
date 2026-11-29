package dw

import Common.sql

/** Advanced SQL on the source: GROUPING SETS / CUBE, set operations, EXISTS, percentiles, and gaps-and-islands with windows. */
object AdvancedSql {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("advanced-sql", delta = false)
    Source.views(spark)
    spark.sql("""CREATE OR REPLACE TEMP VIEW paid_lines AS
                |SELECT c.claim_id, c.member_id, c.provider_id, c.service_date, c.status, p.specialty, p.network, l.paid
                |FROM claims c JOIN claim_lines l USING (claim_id) JOIN providers p USING (provider_id)""".stripMargin)
    println("-- 1. GROUPING SETS: several groupings in one pass")
    sql(spark, """SELECT network, status, count(DISTINCT claim_id) AS claims, sum(paid) AS paid
                 |FROM paid_lines
                 |GROUP BY GROUPING SETS ((network, status), (network), ())
                 |ORDER BY network NULLS LAST, status NULLS LAST""".stripMargin)
    println("-- 2. Set operations: members who saw Cardiology in 2025 AND in 2026; 2025 only")
    sql(spark, """WITH cardio AS (SELECT DISTINCT member_id, year(service_date) AS y FROM paid_lines WHERE specialty = 'Cardiology')
                 |SELECT (SELECT count(*) FROM (SELECT member_id FROM cardio WHERE y = 2025 INTERSECT SELECT member_id FROM cardio WHERE y = 2026)) AS both_years,
                 |       (SELECT count(*) FROM (SELECT member_id FROM cardio WHERE y = 2025 EXCEPT SELECT member_id FROM cardio WHERE y = 2026)) AS only_2025,
                 |       (SELECT count(*) FROM (SELECT member_id FROM cardio UNION SELECT member_id FROM cardio)) AS any_year""".stripMargin)
    println("-- 3. Percentiles: paid per claim by specialty")
    sql(spark, """WITH per_claim AS (SELECT claim_id, specialty, sum(paid) AS paid FROM paid_lines WHERE status = 'PAID' GROUP BY 1, 2)
                 |SELECT specialty, count(*) AS claims, percentile_approx(paid, 0.5) AS median, percentile_approx(paid, 0.9) AS p90, max(paid) AS max
                 |FROM per_claim GROUP BY specialty ORDER BY median DESC""".stripMargin)
    println("-- 4. Gaps and islands: each member's longest run of consecutive months with a claim")
    sql(spark, """WITH months AS (
                 |  SELECT DISTINCT member_id, year(service_date) * 12 + month(service_date) AS m FROM claims
                 |), islands AS (
                 |  SELECT member_id, m, m - row_number() OVER (PARTITION BY member_id ORDER BY m) AS island FROM months
                 |), runs AS (
                 |  SELECT member_id, island, count(*) AS months FROM islands GROUP BY member_id, island
                 |)
                 |SELECT longest_run, count(*) AS members FROM (SELECT member_id, max(months) AS longest_run FROM runs GROUP BY member_id)
                 |GROUP BY longest_run ORDER BY longest_run DESC LIMIT 6""".stripMargin)
    println("-- 5. Correlated EXISTS: members who changed plan and had claims both before and after the change")
    sql(spark, """SELECT count(*) AS members_with_claims_on_both_sides
                 |FROM member_changes ch
                 |WHERE ch.new_plan IS NOT NULL
                 |  AND EXISTS (SELECT 1 FROM claims c WHERE c.member_id = ch.member_id AND c.service_date <  ch.effective_date)
                 |  AND EXISTS (SELECT 1 FROM claims c WHERE c.member_id = ch.member_id AND c.service_date >= ch.effective_date)""".stripMargin)
    spark.stop()
  }
}
