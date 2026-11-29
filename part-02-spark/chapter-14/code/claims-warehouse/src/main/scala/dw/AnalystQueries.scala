package dw

import Common.sql

/** How an analyst uses the star: three typical questions, each one fact plus the dimensions it needs. Run after ClaimsWarehouse. */
object AnalystQueries {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("analyst-queries")
    println("-- 1. PMPM by age band in 2026 (a derived attribute, computed from the dimension)")
    sql(spark, """SELECT CASE WHEN 2026 - m.birth_year < 30 THEN 'under 30' WHEN 2026 - m.birth_year < 50 THEN '30-49'
                 |            WHEN 2026 - m.birth_year < 65 THEN '50-64' ELSE '65+' END AS age_band,
                 |       sum(f.member_months) AS member_months, round(sum(f.paid) / sum(f.member_months), 2) AS pmpm
                 |FROM dw.fact_member_month f JOIN dw.dim_member m USING (member_sk)
                 |WHERE f.month_key BETWEEN 202601 AND 202609                     -- complete months only
                 |GROUP BY 1 ORDER BY min(2026 - m.birth_year)""".stripMargin)
    println("-- 2. Claims per quarter for one diagnosis category, with the change from the previous quarter")
    sql(spark, """WITH q AS (
                 |  SELECT d.year, d.quarter, count(DISTINCT f.claim_id) AS claims
                 |  FROM dw.fact_claim_line f JOIN dw.dim_date d ON d.date_key = f.service_date_key
                 |  JOIN dw.dim_diagnosis dx USING (diagnosis_sk)
                 |  WHERE dx.category = 'Respiratory' GROUP BY 1, 2
                 |)
                 |SELECT year, quarter, claims, claims - lag(claims) OVER (ORDER BY year, quarter) AS change
                 |FROM q ORDER BY year, quarter""".stripMargin)
    println("-- 3. Providers with the highest paid amount per claim, among those with at least 700 paid claims")
    sql(spark, """SELECT p.provider_id, p.name, p.specialty, count(DISTINCT f.claim_id) AS claims,
                 |       round(sum(f.paid) / count(DISTINCT f.claim_id), 2) AS paid_per_claim
                 |FROM dw.fact_claim_line f JOIN dw.dim_provider p USING (provider_sk)
                 |WHERE f.status = 'PAID'
                 |GROUP BY 1, 2, 3
                 |HAVING count(DISTINCT f.claim_id) >= 700
                 |ORDER BY paid_per_claim DESC LIMIT 5""".stripMargin)
    spark.stop()
  }
}
