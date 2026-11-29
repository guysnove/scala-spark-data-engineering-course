package solutions

import dw.Common

/** Independent A: from the accumulating snapshot, payment speed by specialty, and the age of claims not yet paid. */
object PaymentLag {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("payment-lag")
    spark.sql("""SELECT p.specialty, count(*) AS paid_claims, round(avg(f.days_to_adjudicate), 1) AS avg_days_to_adjudicate,
                |       round(avg(f.days_to_pay), 1) AS avg_days_to_pay, percentile_approx(f.days_to_pay, 0.9) AS p90_days_to_pay
                |FROM dw.fact_claim_lifecycle f JOIN dw.dim_provider p USING (provider_sk)
                |WHERE f.status = 'PAID' GROUP BY 1 ORDER BY avg_days_to_pay DESC""".stripMargin).show(false)
    println("-- claims not paid yet, by status and age on 31 Oct 2026 (days since submission)")
    spark.sql("""SELECT f.status, CASE WHEN age <= 7 THEN '0-7' WHEN age <= 14 THEN '8-14' WHEN age <= 30 THEN '15-30' ELSE '30+' END AS age_band, count(*) AS claims
                |FROM (SELECT f.*, datediff(DATE'2026-10-31', to_date(CAST(submitted_date_key AS STRING), 'yyyyMMdd')) AS age
                |      FROM dw.fact_claim_lifecycle f WHERE paid_date_key IS NULL) f
                |GROUP BY 1, 2 ORDER BY 1, 2""".stripMargin).show(false)
    spark.stop()
  }
}
