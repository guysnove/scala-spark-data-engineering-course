package dw

import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.execution.FileSourceScanExec

/** Warehouse performance: the same question on the source, the star and a mart; broadcast dimensions;
  * star vs snowflake; and clustering the fact table for data skipping. Run after ClaimsWarehouse. */
object Performance {
  def joins(df: DataFrame) = df.queryExecution.executedPlan.toString.linesIterator.map(_.trim).filter(_.contains("Join")).map(_.replaceAll("^[^A-Za-z]*", "").takeWhile(_ != ' ')).toSeq
  def filesRead(spark: SparkSession, q: String): String = {
    spark.conf.set("spark.sql.adaptive.enabled", "false")
    val df = spark.sql(q); df.collect()
    val scans = df.queryExecution.executedPlan.collect { case s: FileSourceScanExec if s.tableIdentifier.exists(_.table == "fact_claim_line") => s }
    spark.conf.set("spark.sql.adaptive.enabled", "true")
    val m = scans.head.metrics; f"files read ${m("numFiles").value} of ${spark.sql("DESCRIBE DETAIL dw.fact_claim_line").first().getAs[Long]("numFiles")}, ${m("filesSize").value / 1e6}%.1f MB"
  }
  def main(args: Array[String]): Unit = {
    val spark = Common.session("performance")
    Source.views(spark)
    println("-- 1. One question, three places: total paid and members for GOLD in June 2026")
    val fromSource = """SELECT count(DISTINCT c.member_id) AS members, sum(l.paid) AS paid
      |FROM claim_lines l JOIN claims c USING (claim_id)
      |JOIN members m USING (member_id)
      |LEFT JOIN member_changes ch ON ch.member_id = c.member_id AND ch.effective_date <= c.service_date
      |WHERE coalesce(ch.new_plan, m.plan) = 'GOLD' AND c.service_date BETWEEN DATE'2026-06-01' AND DATE'2026-06-30'""".stripMargin
    val fromStar = """SELECT count(DISTINCT m.member_id) AS members, sum(f.paid) AS paid
      |FROM dw.fact_claim_line f JOIN dw.dim_member m USING (member_sk) JOIN dw.dim_date d ON d.date_key = f.service_date_key
      |WHERE m.plan = 'GOLD' AND d.month_key = 202606""".stripMargin
    val fromMart = "SELECT paid FROM mart_finance.pmpm_by_plan WHERE plan = 'GOLD' AND month_key = 202606"
    for ((label, q) <- Seq("source (normalised; plan logic by hand)" -> fromSource, "star schema" -> fromStar, "data mart (pre-aggregated)" -> fromMart)) {
      Common.time(label)(spark.sql(q).collect()); Common.time(label + ", 2nd run")(spark.sql(q).collect()); val r = Common.time(label + ", 3rd run")(spark.sql(q).collect())
      println("   -> " + r.head.toSeq.mkString(", "))
    }
    println("   (the source query treats a plan change correctly only because each member changes at most once: the star encodes it once, for everyone)")
    println("\n-- 2. The star's joins: small dimensions are broadcast")
    println("   " + joins(spark.sql(fromStar)).mkString(", "))

    println("\n-- 3. Star vs snowflake: specialty as its own table")
    spark.sql("""CREATE OR REPLACE TABLE dw.dim_specialty USING DELTA AS
                |SELECT row_number() OVER (ORDER BY specialty) AS specialty_sk, specialty FROM (SELECT DISTINCT specialty FROM dw.dim_provider)""".stripMargin)
    spark.sql("""CREATE OR REPLACE TABLE dw.dim_provider_sf USING DELTA AS
                |SELECT p.provider_sk, p.provider_id, p.name, s.specialty_sk, p.network FROM dw.dim_provider p JOIN dw.dim_specialty s USING (specialty)""".stripMargin)
    val star = "SELECT p.specialty, sum(f.paid) AS paid FROM dw.fact_claim_line f JOIN dw.dim_provider p USING (provider_sk) GROUP BY 1"
    val snow = """SELECT s.specialty, sum(f.paid) AS paid FROM dw.fact_claim_line f JOIN dw.dim_provider_sf p USING (provider_sk)
                 |JOIN dw.dim_specialty s USING (specialty_sk) GROUP BY 1""".stripMargin
    for ((label, q) <- Seq("star" -> star, "snowflake" -> snow)) {
      spark.sql(q).collect(); Common.time(label)(spark.sql(q).collect()); println(s"   joins: ${joins(spark.sql(q)).mkString(", ")}")
    }
    println(s"   same answer: ${spark.sql(star).orderBy("specialty").collect().toSeq == spark.sql(snow).orderBy("specialty").collect().toSeq}")

    println("\n-- 4. Clustering the fact table by date for data skipping")
    val oneMonth = "SELECT sum(paid) FROM dw.fact_claim_line WHERE service_date_key BETWEEN 20260601 AND 20260630"
    spark.conf.set("spark.databricks.delta.optimize.maxFileSize", 1024L * 1024)   // small files, so skipping is visible on a laptop
    println("   before: " + filesRead(spark, oneMonth))
    spark.sql("OPTIMIZE dw.fact_claim_line ZORDER BY (service_date_key)").selectExpr("metrics.numFilesRemoved", "metrics.numFilesAdded").show()
    println("   after:  " + filesRead(spark, oneMonth))
    spark.stop()
  }
}
