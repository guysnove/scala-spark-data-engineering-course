package dw

import Common.sql

/** Dimension patterns on the finished warehouse: a role-playing date dimension, a junk dimension,
  * a late-arriving fact, and CUBE for every combination of subtotals. Run after ClaimsWarehouse. */
object Patterns {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("patterns")
    println("-- 1. Role-playing dimension: dim_date plays three roles (service, submitted, paid) for each claim")
    sql(spark, """SELECT sd.year AS service_year, pd.year AS paid_year, count(*) AS paid_claims, round(avg(f.days_to_pay), 1) AS avg_days_to_pay
                 |FROM dw.fact_claim_lifecycle f
                 |JOIN dw.dim_date sd ON sd.date_key = f.service_date_key        -- role: service date
                 |JOIN dw.dim_date pd ON pd.date_key = f.paid_date_key           -- role: paid date
                 |GROUP BY 1, 2 ORDER BY 1, 2""".stripMargin)
    sql(spark, """SELECT sd.month_name AS service_month, count(*) AS claims_paid_in_the_next_year
                 |FROM dw.fact_claim_lifecycle f
                 |JOIN dw.dim_date sd ON sd.date_key = f.service_date_key
                 |JOIN dw.dim_date pd ON pd.date_key = f.paid_date_key
                 |WHERE pd.year = sd.year + 1 GROUP BY sd.month, sd.month_name ORDER BY sd.month""".stripMargin)

    println("-- 2. Junk dimension: low-cardinality flags combined into one small table")
    spark.sql("""CREATE OR REPLACE TABLE dw.dim_claim_profile USING DELTA AS
                |SELECT row_number() OVER (ORDER BY status, network, weekend_service) AS profile_sk, status, network, weekend_service
                |FROM (SELECT DISTINCT f.status, p.network, d.is_weekend AS weekend_service
                |      FROM dw.fact_claim_lifecycle f JOIN dw.dim_provider p USING (provider_sk) JOIN dw.dim_date d ON d.date_key = f.service_date_key)""".stripMargin)
    sql(spark, "SELECT * FROM dw.dim_claim_profile ORDER BY profile_sk")
    println("   3 flags on 300,000 claims become one small key: " + spark.table("dw.dim_claim_profile").count() + " rows instead of 3 extra columns on every fact row")

    println("-- 3. A late-arriving fact: a claim for 15 March arrives after the member changed plan in the spring")
    val m = spark.sql("""SELECT c.member_id FROM dw.dim_member c
                        |JOIN dw.dim_member o ON o.member_id = c.member_id AND NOT o.is_current AND o.plan <> c.plan
                        |WHERE c.is_current AND o.effective_to BETWEEN DATE'2026-04-01' AND DATE'2026-06-30'
                        |ORDER BY c.member_id LIMIT 1""".stripMargin).first()
    val id = m.getString(0)
    sql(spark, s"SELECT member_sk, member_id, plan, region, effective_from, effective_to, is_current FROM dw.dim_member WHERE member_id = '$id' ORDER BY effective_from")
    spark.sql(s"SELECT 'CLATE01' AS claim_id, '$id' AS member_id, DATE'2026-03-15' AS service_date").createOrReplaceTempView("late_claim")
    sql(spark, """SELECT l.claim_id, l.service_date, d.member_sk, d.plan AS plan_on_service_date,
                 |       (SELECT plan FROM dw.dim_member c WHERE c.member_id = l.member_id AND c.is_current) AS plan_today
                 |FROM late_claim l JOIN dw.dim_member d
                 |  ON d.member_id = l.member_id AND l.service_date BETWEEN d.effective_from AND d.effective_to""".stripMargin)
    println("   the as-of join finds the version that was valid on the service date, however late the claim arrives")

    println("-- 4. CUBE: subtotals for every combination of plan and network, in one query")
    sql(spark, """SELECT m.plan, p.network, round(sum(f.paid) / 1e6, 2) AS paid_millions, grouping_id(m.plan, p.network) AS level
                 |FROM dw.fact_claim_line f JOIN dw.dim_member m USING (member_sk) JOIN dw.dim_provider p USING (provider_sk)
                 |GROUP BY CUBE (m.plan, p.network)
                 |ORDER BY level, m.plan, p.network""".stripMargin)
    spark.stop()
  }
}
