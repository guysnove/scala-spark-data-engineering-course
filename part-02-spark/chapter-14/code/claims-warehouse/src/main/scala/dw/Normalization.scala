package dw

import Common.sql

/** Normalisation on a flat extract: redundancy, an update anomaly, decomposition to 3NF, and denormalising back. */
object Normalization {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("normalization", delta = false)
    spark.read.option("header", "true").option("inferSchema", "true").csv("data/extract")
      .withColumn("paid", org.apache.spark.sql.functions.col("paid").cast("decimal(12,2)")).createOrReplaceTempView("extract")
    println("-- 1. The flat extract: one row per claim line, with everything copied onto it")
    sql(spark, "SELECT claim_id, line_no, member_id, name, region, plan, provider_name, specialty, diagnosis, procedure_code, paid FROM extract ORDER BY claim_id, line_no LIMIT 4")
    println("-- 2. Redundancy: how many times is each fact stored?")
    sql(spark, """SELECT count(*) AS rows, count(DISTINCT member_id) AS members, count(DISTINCT provider_id) AS providers,
                 |       round(count(*) / count(DISTINCT member_id), 1) AS copies_per_member_fact
                 |FROM extract""".stripMargin)
    println("-- 3. An update anomaly: one member, two different regions")
    sql(spark, "SELECT member_id, collect_set(region) AS regions, count(*) AS rows FROM extract GROUP BY member_id HAVING size(collect_set(region)) > 1")

    println("-- 4. Decompose: each fact in exactly one place (3NF)")
    spark.sql("""CREATE OR REPLACE TEMP VIEW n_members AS
                |SELECT member_id, max_by(name, cnt) AS name, max_by(region, cnt) AS region, max_by(plan, cnt) AS plan
                |FROM (SELECT member_id, name, region, plan, count(*) AS cnt FROM extract GROUP BY ALL) GROUP BY member_id""".stripMargin)
    spark.sql("CREATE OR REPLACE TEMP VIEW n_providers AS SELECT DISTINCT provider_id, provider_name, specialty FROM extract")
    spark.sql("CREATE OR REPLACE TEMP VIEW n_diagnoses AS SELECT DISTINCT diagnosis_code, diagnosis, diagnosis_category FROM extract")
    spark.sql("CREATE OR REPLACE TEMP VIEW n_claims AS SELECT DISTINCT claim_id, service_date, member_id, provider_id, diagnosis_code FROM extract")
    spark.sql("CREATE OR REPLACE TEMP VIEW n_lines AS SELECT claim_id, line_no, procedure_code, units, paid FROM extract")
    sql(spark, """SELECT 'n_members' AS table_name, count(*) AS rows FROM n_members UNION ALL SELECT 'n_providers', count(*) FROM n_providers
                 |UNION ALL SELECT 'n_diagnoses', count(*) FROM n_diagnoses UNION ALL SELECT 'n_claims', count(*) FROM n_claims
                 |UNION ALL SELECT 'n_lines', count(*) FROM n_lines""".stripMargin)
    sql(spark, "SELECT * FROM n_members WHERE member_id = 'M04350'")

    println("-- 5. Denormalise again, on purpose, for reading: one join, the same rows back")
    sql(spark, """SELECT count(*) AS rows, sum(l.paid) AS paid
                 |FROM n_lines l JOIN n_claims c USING (claim_id) JOIN n_members m USING (member_id)
                 |JOIN n_providers p USING (provider_id) JOIN n_diagnoses d USING (diagnosis_code)""".stripMargin)
    sql(spark, "SELECT count(*) AS rows, sum(paid) AS paid FROM extract")
    spark.stop()
  }
}
