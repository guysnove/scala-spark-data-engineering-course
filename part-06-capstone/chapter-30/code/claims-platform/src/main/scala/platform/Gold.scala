package platform

import cloud.{Args, Log, Replace}
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._

/** The business tables (gold), recomputed from silver after every load:
  *   gold.member_month        claims and paid per member per month           (Chapter 25; written by the pipeline)
  *   gold.paid_by_plan_month  claims and paid per plan per month: each claim priced by the plan VALID ON ITS SERVICE DATE
  *   gold.ops_daily           per load day: files, rows, quarantine rate, late arrivals, arrival lag */
object Gold {
  val LateDays = 60   // a claim whose care was more than 60 days before it arrived is "late-arriving"

  /** Point-in-time join: equality on member_id (so Spark can use a hash join), the date range as a filter. */
  def paidByPlanMonth(claims: DataFrame, plans: DataFrame): DataFrame =
    claims.join(broadcast(plans), claims("member_id") === plans("member_id") &&
        claims("service_date").between(plans("valid_from"), plans("valid_to")), "left")
      .groupBy(date_format(claims("service_date"), "yyyy-MM").as("month"), coalesce(plans("plan"), lit("NO PLAN ON FILE")).as("plan"))
      .agg(count("*").as("claims"), sum(when(claims("status") === "PAID", claims("amount"))).as("paid"))

  def opsDaily(bronze: DataFrame, quarantine: DataFrame, fileLog: DataFrame): DataFrame = {
    val parsed = bronze.select(col("load_day"), expr("try_to_date(trim(service_date), 'yyyy-MM-dd')").as("sd"))
      .withColumn("lag", datediff(col("load_day"), col("sd")))
    val rows = parsed.groupBy("load_day").agg(count("*").as("rows_read"), sum(when(col("lag") > LateDays, 1).otherwise(0)).as("late_arriving"),
      percentile_approx(col("lag"), lit(0.5), lit(1000)).as("median_lag_days"))
    val q = quarantine.groupBy("load_day").agg(count("*").as("quarantined"))
    val latest = fileLog.withColumn("_n", row_number().over(org.apache.spark.sql.expressions.Window.partitionBy("file_name").orderBy(col("logged_at").desc))).filter(col("_n") === 1)
    val f = latest.groupBy(col("day").cast("date").as("load_day")).agg(sum(when(col("status") === "LOADED", 1).otherwise(0)).as("files_loaded"),
      sum(when(col("status") === "DUPLICATE", 1).otherwise(0)).as("duplicates"), sum(when(col("status") === "REJECTED", 1).otherwise(0)).as("rejected"))
    rows.join(q, Seq("load_day"), "left").join(f, Seq("load_day"), "left").na.fill(0, Seq("quarantined", "files_loaded", "duplicates", "rejected"))
      .withColumn("quarantine_pct", round(col("quarantined") * 100.0 / col("rows_read"), 2)).orderBy("load_day")
  }

  def run(spark: SparkSession, cat: String): Unit = {
    spark.sparkContext.setJobDescription("gold_plan")
    Replace(paidByPlanMonth(spark.table(s"$cat.silver.claims"), spark.table(s"$cat.silver.member_plans")), s"$cat.gold.paid_by_plan_month")
    spark.sparkContext.setJobDescription("gold_ops")
    Replace(opsDaily(spark.table(s"$cat.bronze.claims_raw"), spark.table(s"$cat.silver.claims_quarantine"), spark.table(s"$cat.ops.file_log")), s"$cat.gold.ops_daily")
    Log("event" -> "gold", "paid_by_plan_month" -> spark.table(s"$cat.gold.paid_by_plan_month").count(), "ops_daily" -> spark.table(s"$cat.gold.ops_daily").count())
  }

  def main(argv: Array[String]): Unit = { val a = Args.parse(argv); run(SparkSession.builder().getOrCreate(), a("catalog")) }
}

/** A full reprocessing request: rebuild silver and gold from bronze, every day in order, then prove nothing changed
  * that shouldn't have: the same claims, the same amounts, the same gold totals as before. */
object Reprocess {
  def totals(spark: SparkSession, cat: String): Seq[(String, String)] = {
    def one(sql: String) = spark.sql(sql).first().toSeq.map(String.valueOf).mkString(" / ")
    Seq("silver.claims (rows / amount)" -> one(s"SELECT count(*), sum(amount) FROM $cat.silver.claims"),
        "silver.claims_history (rows)" -> one(s"SELECT count(*) FROM $cat.silver.claims_history"),
        "silver.claims_quarantine (rows)" -> one(s"SELECT count(*) FROM $cat.silver.claims_quarantine"),
        "gold.member_month (rows / paid)" -> one(s"SELECT count(*), sum(paid) FROM $cat.gold.member_month"),
        "gold.paid_by_plan_month (rows / paid)" -> one(s"SELECT count(*), sum(paid) FROM $cat.gold.paid_by_plan_month"))
  }
  def main(argv: Array[String]): Unit = {
    val a = Args.parse(argv); val spark = SparkSession.builder().getOrCreate(); val cat = a("catalog"); val runId = a.get("run_id").getOrElse("local")
    val before = totals(spark, cat)
    val days = spark.table(s"$cat.bronze.claims_raw").select(col("load_day").cast("string")).distinct().collect().map(_.getString(0)).sorted
    Log("run" -> runId, "event" -> "reprocess_start", "days" -> days.mkString(","))
    Seq("silver.claims", "silver.claims_history", "silver.claims_quarantine").foreach(t => spark.sql(s"DELETE FROM $cat.$t"))
    val t0 = System.currentTimeMillis()
    days.foreach(d => cloud.CloudPipeline.run(spark, cat, "", d, d, s"$runId-$d", ingested = true))
    Gold.run(spark, cat)
    val after = totals(spark, cat)
    before.zip(after).foreach { case ((k, b), (_, x)) => Log("run" -> runId, "event" -> "reprocess_check", "table" -> k, "before" -> b, "after" -> x, "same" -> (b == x)) }
    Log("run" -> runId, "event" -> "reprocess_done", "days" -> days.length, "ms" -> (System.currentTimeMillis() - t0))
    val diff = before.zip(after).filter { case ((_, b), (_, x)) => b != x }
    require(diff.isEmpty, "reprocessing changed: " + diff.map { case ((k, b), (_, x)) => s"$k $b -> $x" }.mkString("; "))
  }
}
