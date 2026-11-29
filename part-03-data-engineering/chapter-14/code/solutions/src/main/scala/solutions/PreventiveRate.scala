package solutions

import dw.Common

/** Independent C: a small mart for one team: the share of enrolled members with at least one Preventive claim, per region and year. */
object PreventiveRate {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("preventive-rate")
    spark.sql("CREATE DATABASE IF NOT EXISTS mart_quality")
    spark.sql("""CREATE OR REPLACE TABLE mart_quality.preventive_rate USING DELTA AS
                |WITH enrolled AS (            -- denominator: members enrolled at any time in the year, in their region then
                |  SELECT DISTINCT f.month_key DIV 100 AS year, m.region, m.member_id
                |  FROM dw.fact_member_month f JOIN dw.dim_member m USING (member_sk)
                |), screened AS (             -- numerator: members with a Preventive claim that year, in the region at service time
                |  SELECT DISTINCT d.year, m.region, m.member_id
                |  FROM dw.fact_claim_line f JOIN dw.dim_member m USING (member_sk) JOIN dw.dim_diagnosis dx USING (diagnosis_sk)
                |  JOIN dw.dim_date d ON d.date_key = f.service_date_key
                |  WHERE dx.category = 'Preventive'
                |)
                |SELECT e.year, e.region, count(*) AS enrolled_members, count(s.member_id) AS with_preventive_claim,
                |       round(100.0 * count(s.member_id) / count(*), 1) AS pct
                |FROM enrolled e LEFT JOIN screened s USING (year, region, member_id)
                |GROUP BY 1, 2""".stripMargin)
    spark.sql("SELECT * FROM mart_quality.preventive_rate ORDER BY year, pct DESC").show(20, false)
    spark.stop()
  }
}
