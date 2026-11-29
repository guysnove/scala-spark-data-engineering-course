package orch

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

/** Stage 1, ingest: the day's file into bronze, replacing that date's partition (safe to re-run). */
object Ingest extends Job("ingest") {
  def run(spark: SparkSession, date: String, args: List[String]): String = {
    val df = spark.read.option("header", "true").csv(s"data/landing/claims_$date.csv").withColumn("load_date", lit(date))
    if (!spark.catalog.tableExists("bronze.claims")) df.write.format("delta").partitionBy("load_date").saveAsTable("bronze.claims")
    else df.write.format("delta").mode("overwrite").option("replaceWhere", s"load_date = '$date'").saveAsTable("bronze.claims")
    s"${df.count()} rows loaded into bronze.claims"
  }
}

/** Stage 2, validate: measure, then print QUALITY=PASS|WARN|FAIL as the last line. The orchestrator decides what to do. */
object Validate extends Job("validate") {
  def run(spark: SparkSession, date: String, args: List[String]): String = {
    val b = spark.table("bronze.claims").filter(col("load_date") === date)
    val n = b.count().toDouble
    val invalid = b.filter(expr("try_cast(amount AS DECIMAL(12,2))").isNull || col("member_id").isNull).count() / n
    val dupes = (n - b.dropDuplicates("claim_id").count()) / n
    val q = if (invalid > 0.02 || dupes > 0.01) "FAIL" else if (invalid > 0.001) "WARN" else "PASS"
    val s = f"invalid ${invalid * 100}%.2f%%, duplicates ${dupes * 100}%.2f%% -> QUALITY=$q"
    import spark.implicits._
    Seq((date, invalid, dupes, q)).toDF("date", "invalid_rate", "duplicate_rate", "quality").write.format("delta").mode("append").saveAsTable("ops.quality")
    s
  }
}

/** Stage 3, transform: silver (typed, valid rows) and gold (daily summary by status), replacing the date's partitions.
  * --sleep N simulates a slow run, to practise timeouts. */
object Transform extends Job("transform") {
  def run(spark: SparkSession, date: String, args: List[String]): String = {
    args.sliding(2).collectFirst { case List("--sleep", s) => s.toInt }.filter(_ > 0).foreach { s => println(s"simulating a slow transform: sleeping $s s"); Thread.sleep(s * 1000L) }
    val silver = spark.table("bronze.claims").filter(col("load_date") === date)
      .withColumn("amount", expr("try_cast(amount AS DECIMAL(12,2))")).filter(col("amount").isNotNull && col("member_id").isNotNull)
      .dropDuplicates("claim_id").withColumn("service_date", to_date(col("service_date")))
    def put(df: org.apache.spark.sql.DataFrame, t: String) =
      if (!spark.catalog.tableExists(t)) df.write.format("delta").partitionBy("load_date").saveAsTable(t)
      else df.write.format("delta").mode("overwrite").option("replaceWhere", s"load_date = '$date'").saveAsTable(t)
    put(silver, "silver.claims")
    put(silver.groupBy("load_date", "status").agg(count(lit(1)).as("claims"), sum("amount").as("amount")), "gold.daily_summary")
    s"${spark.table("silver.claims").filter(col("load_date") === date).count()} rows in silver.claims; gold.daily_summary refreshed"
  }
}

/** Stage 4, reconcile: bronze = silver + rejected, and gold = silver. A file in data/flaky/ makes the first attempt fail
  * (a simulated transient error, to practise retries). */
object Reconcile extends Job("reconcile") {
  def run(spark: SparkSession, date: String, args: List[String]): String = {
    val flaky = new java.io.File(s"data/flaky/reconcile_$date")
    if (flaky.exists()) { flaky.delete(); throw new java.io.IOException("simulated transient error: metastore busy (try again)") }
    val b = spark.table("bronze.claims").filter(col("load_date") === date)
    val s = spark.table("silver.claims").filter(col("load_date") === date)
    val rejected = b.filter(expr("try_cast(amount AS DECIMAL(12,2))").isNull || col("member_id").isNull).select("claim_id").distinct().count()
    val dups = b.count() - b.dropDuplicates("claim_id").count()
    val gold = spark.table("gold.daily_summary").filter(col("load_date") === date).agg(sum("claims"), sum("amount")).first()
    val silverSum = s.agg(sum("amount")).first().getDecimal(0)
    val ok = b.count() == s.count() + rejected + dups && gold.getLong(0) == s.count() && gold.getDecimal(1).compareTo(silverSum) == 0
    val msg = s"bronze ${b.count()} = silver ${s.count()} + rejected $rejected + duplicates $dups; gold ${gold.getLong(0)} claims, ${gold.getDecimal(1)} = silver $silverSum"
    if (!ok) throw new IllegalStateException("MISMATCH: " + msg)
    msg
  }
}

/** Stage 5, report: a small CSV for the business, from gold. */
object Report extends Job("report") {
  def run(spark: SparkSession, date: String, args: List[String]): String = {
    val g = spark.table("gold.daily_summary").filter(col("load_date") === date).orderBy("status")
    MakeFeed.writeOne(g.select("load_date", "status", "claims", "amount"), s"reports/claims_$date.csv")
    s"reports/claims_$date.csv: ${g.collect().map(r => s"${r.getAs[String]("status")} ${r.getAs[Long]("claims")}").mkString(", ")}"
  }
}

/** Stage 0 for failed quality: record why the day was not published (the alert itself is sent by Airflow). */
object Quarantine extends Job("quarantine") {
  def run(spark: SparkSession, date: String, args: List[String]): String = {
    val q = spark.table("ops.quality").filter(col("date") === date).orderBy(desc("invalid_rate")).first()
    s"$date held back: invalid ${q.getAs[Double]("invalid_rate") * 100}% of rows; silver and gold not refreshed for this date"
  }
}

/** Monitoring from the jobs' own records. */
object JobRuns {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("job-runs")
    spark.sql("SELECT date, job, attempt, status, round(seconds, 1) AS seconds, airflow_run_id FROM ops.job_runs ORDER BY finished_at").show(60, false)
    spark.stop()
  }
}
