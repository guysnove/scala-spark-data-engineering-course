package dw

import org.apache.spark.sql.SparkSession

/** The practical project: a dimensional (star schema) warehouse for synthetic healthcare-claims reporting.
  *   sbt "runMain dw.ClaimsWarehouse dims"    dim_date, dim_diagnosis, dim_procedure, dim_member and dim_provider (initial versions)
  *   sbt "runMain dw.ClaimsWarehouse scd"     apply member changes (type 2) and provider updates (type 1 name, type 2 network)
  *   sbt "runMain dw.ClaimsWarehouse facts"   fact_claim_line, fact_claim_lifecycle, fact_member_month + checks
  *   sbt "runMain dw.ClaimsWarehouse marts"   data marts for finance and for care quality
  *   sbt "runMain dw.ClaimsWarehouse report"  questions answered from the marts and the star */
object ClaimsWarehouse {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("claims-warehouse")
    Source.views(spark)
    args.headOption match {
      case Some("dims")   => dims(spark)
      case Some("scd")    => scd(spark)
      case Some("facts")  => facts(spark)
      case Some("marts")  => marts(spark)
      case Some("report") => report(spark)
      case _              => println("usage: dims | scd | facts | marts | report")
    }
    spark.stop()
  }
  def count(spark: SparkSession, t: String) = spark.table(t).count()

  def dims(spark: SparkSession): Unit = {
    spark.sql("DROP DATABASE IF EXISTS dw CASCADE"); spark.sql("CREATE DATABASE dw")
    // a date dimension: one row per day, with every attribute a report might group or filter by
    spark.sql("""CREATE TABLE dw.dim_date USING DELTA AS
                |SELECT CAST(date_format(d, 'yyyyMMdd') AS INT) AS date_key, d AS date, year(d) AS year, quarter(d) AS quarter,
                |       month(d) AS month, date_format(d, 'MMMM') AS month_name, CAST(date_format(d, 'yyyyMM') AS INT) AS month_key,
                |       dayofweek(d) AS day_of_week, dayofweek(d) IN (1, 7) AS is_weekend
                |FROM (SELECT explode(sequence(DATE'2025-01-01', DATE'2027-12-31')) AS d)""".stripMargin)
    spark.sql("""CREATE TABLE dw.dim_diagnosis (diagnosis_sk BIGINT GENERATED ALWAYS AS IDENTITY, diagnosis_code STRING NOT NULL,
                |  description STRING, category STRING) USING DELTA""".stripMargin)
    spark.sql("INSERT INTO dw.dim_diagnosis (diagnosis_code, description, category) SELECT * FROM diagnoses")
    spark.sql("""CREATE TABLE dw.dim_procedure (procedure_sk BIGINT GENERATED ALWAYS AS IDENTITY, procedure_code STRING NOT NULL,
                |  description STRING, category STRING, standard_price DECIMAL(10,2)) USING DELTA""".stripMargin)
    spark.sql("INSERT INTO dw.dim_procedure (procedure_code, description, category, standard_price) SELECT * FROM procedures")
    // type 2 dimensions: a surrogate key, the business key, attributes, and a validity interval
    spark.sql("""CREATE TABLE dw.dim_member (member_sk BIGINT GENERATED ALWAYS AS IDENTITY, member_id STRING NOT NULL,
                |  name STRING, birth_year INT, region STRING, plan STRING,
                |  effective_from DATE NOT NULL, effective_to DATE NOT NULL, is_current BOOLEAN NOT NULL) USING DELTA""".stripMargin)
    spark.sql("""INSERT INTO dw.dim_member (member_id, name, birth_year, region, plan, effective_from, effective_to, is_current)
                |SELECT member_id, name, birth_year, region, plan, enrolled_from, DATE'9999-12-31', true FROM members""".stripMargin)
    spark.sql("""CREATE TABLE dw.dim_provider (provider_sk BIGINT GENERATED ALWAYS AS IDENTITY, provider_id STRING NOT NULL,
                |  name STRING, specialty STRING, network STRING,
                |  effective_from DATE NOT NULL, effective_to DATE NOT NULL, is_current BOOLEAN NOT NULL) USING DELTA""".stripMargin)
    spark.sql("""INSERT INTO dw.dim_provider (provider_id, name, specialty, network, effective_from, effective_to, is_current)
                |SELECT provider_id, name, specialty, network, DATE'2025-01-01', DATE'9999-12-31', true FROM providers""".stripMargin)
    Seq("dim_date", "dim_diagnosis", "dim_procedure", "dim_member", "dim_provider").foreach(t => println(f"dw.$t%-16s ${count(spark, s"dw.$t")}%,8d rows"))
  }

  def scd(spark: SparkSession): Unit = {
    spark.sql("SELECT member_id, effective_date, new_plan AS plan, new_region AS region FROM member_changes").createOrReplaceTempView("m_changes")
    val (mc, ma) = Scd.type2(spark, "dw.dim_member", "member_id", "m_changes", Seq("plan", "region"), Seq("name", "birth_year"))
    println(f"dim_member, type 2: ${spark.table("m_changes").count()}%,d change rows -> $mc%,d versions closed, $ma%,d added (the rest changed nothing)")
    spark.sql("SELECT provider_id, name FROM provider_updates WHERE name IS NOT NULL").createOrReplaceTempView("p_names")
    println(s"dim_provider, type 1 (name corrections): ${Scd.type1(spark, "dw.dim_provider", "provider_id", "p_names", Seq("name"))} rows overwritten")
    spark.sql("SELECT provider_id, effective_date, network FROM provider_updates WHERE network IS NOT NULL").createOrReplaceTempView("p_network")
    val (pc, pa) = Scd.type2(spark, "dw.dim_provider", "provider_id", "p_network", Seq("network"), Seq("name", "specialty"))
    println(f"dim_provider, type 2 (network): ${spark.table("p_network").count()} change rows -> $pc versions closed, $pa added")
    println("-- the checks every type 2 dimension must pass")
    spark.sql("""SELECT 'dim_member' AS dim, count(*) AS versions, count(DISTINCT member_id) AS keys,
                |       count_if(is_current) AS current_rows,
                |       (SELECT count(*) FROM (SELECT a.member_id FROM dw.dim_member a JOIN dw.dim_member b ON a.member_id = b.member_id
                |          AND a.member_sk < b.member_sk AND a.effective_from <= b.effective_to AND b.effective_from <= a.effective_to)) AS overlaps
                |FROM dw.dim_member
                |UNION ALL
                |SELECT 'dim_provider', count(*), count(DISTINCT provider_id), count_if(is_current),
                |       (SELECT count(*) FROM (SELECT a.provider_id FROM dw.dim_provider a JOIN dw.dim_provider b ON a.provider_id = b.provider_id
                |          AND a.provider_sk < b.provider_sk AND a.effective_from <= b.effective_to AND b.effective_from <= a.effective_to))
                |FROM dw.dim_provider""".stripMargin).show(false)
    println("-- one member's history")
    spark.sql("""SELECT member_sk, member_id, region, plan, effective_from, effective_to, is_current FROM dw.dim_member
                |WHERE member_id = (SELECT min(member_id) FROM member_changes WHERE new_plan IS NOT NULL AND new_region IS NOT NULL)
                |ORDER BY effective_from""".stripMargin).show(false)
  }

  def facts(spark: SparkSession): Unit = {
    // grain: one row per claim line. Dimension keys are looked up AS OF the service date.
    Common.time("fact_claim_line")(spark.sql("""CREATE OR REPLACE TABLE dw.fact_claim_line USING DELTA AS
                |SELECT c.claim_id, l.line_no,                                         -- degenerate dimensions
                |       CAST(date_format(c.service_date, 'yyyyMMdd') AS INT) AS service_date_key,
                |       m.member_sk, p.provider_sk, d.diagnosis_sk, pr.procedure_sk,
                |       c.status, l.units, l.billed, l.allowed, l.paid                   -- measures
                |FROM claim_lines l
                |JOIN claims c USING (claim_id)
                |JOIN dw.dim_member m    ON m.member_id = c.member_id     AND c.service_date BETWEEN m.effective_from AND m.effective_to
                |JOIN dw.dim_provider p  ON p.provider_id = c.provider_id AND c.service_date BETWEEN p.effective_from AND p.effective_to
                |JOIN dw.dim_diagnosis d ON d.diagnosis_code = c.diagnosis_code
                |JOIN dw.dim_procedure pr ON pr.procedure_code = l.procedure_code""".stripMargin))
    // grain: one row per claim; one column per milestone (an accumulating snapshot)
    Common.time("fact_claim_lifecycle")(spark.sql("""CREATE OR REPLACE TABLE dw.fact_claim_lifecycle USING DELTA AS
                |SELECT c.claim_id, f.member_sk, f.provider_sk,
                |       CAST(date_format(c.service_date, 'yyyyMMdd') AS INT) AS service_date_key,
                |       CAST(date_format(c.submitted_date, 'yyyyMMdd') AS INT) AS submitted_date_key,
                |       CAST(date_format(c.adjudicated_date, 'yyyyMMdd') AS INT) AS adjudicated_date_key,
                |       CAST(date_format(c.paid_date, 'yyyyMMdd') AS INT) AS paid_date_key,
                |       datediff(c.adjudicated_date, c.submitted_date) AS days_to_adjudicate,
                |       datediff(c.paid_date, c.submitted_date) AS days_to_pay, c.status
                |FROM claims c
                |JOIN (SELECT DISTINCT claim_id, member_sk, provider_sk FROM dw.fact_claim_line) f USING (claim_id)""".stripMargin))
    // grain: one row per member per month enrolled (a periodic snapshot), including months with no claims
    Common.time("fact_member_month")(spark.sql("""CREATE OR REPLACE TABLE dw.fact_member_month USING DELTA AS
                |WITH months AS (SELECT DISTINCT month_key, min(date) OVER (PARTITION BY month_key) AS month_start FROM dw.dim_date WHERE date <= DATE'2026-10-31'),
                |enrolled AS (
                |  SELECT mo.month_key, m.member_sk, m.member_id FROM months mo
                |  JOIN dw.dim_member m ON mo.month_start BETWEEN m.effective_from AND m.effective_to
                |),
                |usage AS (
                |  SELECT service_date_key DIV 100 AS month_key, m.member_id, count(DISTINCT f.claim_id) AS claims, sum(f.paid) AS paid
                |  FROM dw.fact_claim_line f JOIN dw.dim_member m USING (member_sk) GROUP BY 1, 2
                |)
                |SELECT e.month_key, e.member_sk, 1 AS member_months, coalesce(u.claims, 0) AS claims, coalesce(u.paid, 0) AS paid
                |FROM enrolled e LEFT JOIN usage u ON u.month_key = e.month_key AND u.member_id = e.member_id""".stripMargin))
    println("-- checks: grain, keys, and totals must reconcile with the source")
    spark.sql("""SELECT (SELECT count(*) FROM claim_lines) AS source_lines, (SELECT count(*) FROM dw.fact_claim_line) AS fact_lines,
                |       (SELECT count(DISTINCT claim_id, line_no) FROM dw.fact_claim_line) AS distinct_grain,
                |       (SELECT count_if(member_sk IS NULL OR provider_sk IS NULL OR diagnosis_sk IS NULL OR procedure_sk IS NULL) FROM dw.fact_claim_line) AS missing_keys,
                |       (SELECT sum(paid) FROM claim_lines) AS source_paid, (SELECT sum(paid) FROM dw.fact_claim_line) AS fact_paid,
                |       (SELECT sum(paid) FROM dw.fact_member_month) AS member_month_paid""".stripMargin).show(false)
    spark.sql("""SELECT (SELECT count(*) FROM dw.fact_claim_lifecycle) AS lifecycle_rows, (SELECT count(*) FROM dw.fact_member_month) AS member_months,
                |       (SELECT count(*) FROM dw.fact_member_month WHERE claims = 0) AS months_without_claims""".stripMargin).show(false)
  }

  def marts(spark: SparkSession): Unit = {
    spark.sql("CREATE DATABASE IF NOT EXISTS mart_finance"); spark.sql("CREATE DATABASE IF NOT EXISTS mart_quality")
    // finance: cost per member per month (PMPM), by plan and month, using the plan in force in that month
    spark.sql("""CREATE OR REPLACE TABLE mart_finance.pmpm_by_plan USING DELTA AS
                |SELECT f.month_key, m.plan, sum(f.member_months) AS member_months, sum(f.paid) AS paid,
                |       round(sum(f.paid) / sum(f.member_months), 2) AS pmpm
                |FROM dw.fact_member_month f JOIN dw.dim_member m USING (member_sk)
                |GROUP BY 1, 2""".stripMargin)
    // quality: claims per 1,000 member-months, by region and diagnosis category
    spark.sql("""CREATE OR REPLACE TABLE mart_quality.utilisation USING DELTA AS
                |WITH claims AS (
                |  SELECT m.region, d.category, count(DISTINCT f.claim_id) AS claims
                |  FROM dw.fact_claim_line f JOIN dw.dim_member m USING (member_sk) JOIN dw.dim_diagnosis d USING (diagnosis_sk)
                |  GROUP BY 1, 2
                |), exposure AS (
                |  SELECT m.region, sum(f.member_months) AS member_months FROM dw.fact_member_month f JOIN dw.dim_member m USING (member_sk) GROUP BY 1
                |)
                |SELECT c.region, c.category, c.claims, e.member_months, round(1000.0 * c.claims / e.member_months, 1) AS claims_per_1000_mm
                |FROM claims c JOIN exposure e USING (region)""".stripMargin)
    spark.sql("""CREATE OR REPLACE TABLE mart_finance.payment_speed USING DELTA AS
                |SELECT p.network, d.year, count(*) AS paid_claims, round(avg(days_to_pay), 1) AS avg_days_to_pay,
                |       round(100.0 * count_if(days_to_pay <= 30) / count(*), 1) AS pct_within_30_days
                |FROM dw.fact_claim_lifecycle f JOIN dw.dim_provider p USING (provider_sk) JOIN dw.dim_date d ON d.date_key = f.service_date_key
                |WHERE f.status = 'PAID' GROUP BY 1, 2""".stripMargin)
    Seq("mart_finance.pmpm_by_plan", "mart_quality.utilisation", "mart_finance.payment_speed").foreach(t => println(f"$t%-28s ${count(spark, t)}%,6d rows"))
  }

  def report(spark: SparkSession): Unit = {
    println("-- PMPM by plan, last 4 months")
    spark.sql("SELECT * FROM mart_finance.pmpm_by_plan WHERE month_key >= 202607 ORDER BY month_key, plan").show(false)
    println("-- utilisation: the 6 highest region x category rates")
    spark.sql("SELECT * FROM mart_quality.utilisation ORDER BY claims_per_1000_mm DESC LIMIT 6").show(false)
    println("-- payment speed by network")
    spark.sql("SELECT * FROM mart_finance.payment_speed ORDER BY network, year").show(false)
    println("-- historical tracking: 2025 paid by plan AS IT WAS (type 2 key) vs by TODAY's plan (current row)")
    spark.sql("""WITH f AS (SELECT f.paid, m.member_id, m.plan AS plan_then FROM dw.fact_claim_line f JOIN dw.dim_member m USING (member_sk)
                |           WHERE f.service_date_key BETWEEN 20250101 AND 20251231),
                |cur AS (SELECT member_id, plan AS plan_now FROM dw.dim_member WHERE is_current)
                |SELECT plan, sum(paid_then) AS paid_as_it_was, sum(paid_now) AS paid_by_todays_plan, sum(paid_now) - sum(paid_then) AS difference
                |FROM (SELECT plan_then AS plan, paid AS paid_then, 0 AS paid_now FROM f
                |      UNION ALL SELECT plan_now, 0, paid FROM f JOIN cur USING (member_id))
                |GROUP BY plan ORDER BY plan""".stripMargin).show(false)
  }
}
