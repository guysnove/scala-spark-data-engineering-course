package solutions

import dw.Common

/** Independent B: PMPM by region and month, with a 3-month rolling PMPM (a range frame over a month index). */
object RollingPmpm {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("rolling-pmpm")
    spark.sql("""WITH monthly AS (
                |  SELECT m.region, f.month_key, (f.month_key DIV 100) * 12 + f.month_key % 100 AS month_idx,
                |         sum(f.member_months) AS mm, sum(f.paid) AS paid
                |  FROM dw.fact_member_month f JOIN dw.dim_member m USING (member_sk) GROUP BY 1, 2, 3
                |)
                |SELECT region, month_key, round(paid / mm, 2) AS pmpm,
                |       round(sum(paid) OVER w / sum(mm) OVER w, 2) AS pmpm_rolling_3m
                |FROM monthly
                |WHERE region = 'North' AND month_key >= 202601
                |WINDOW w AS (PARTITION BY region ORDER BY month_idx RANGE BETWEEN 2 PRECEDING AND CURRENT ROW)
                |ORDER BY month_key""".stripMargin).show(false)
    spark.stop()
  }
}
