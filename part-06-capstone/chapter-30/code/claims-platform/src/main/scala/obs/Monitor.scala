package obs

import cloud.{Args, Log, Transform}
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._

/** The monitor: runs after every load (even a failed one) and judges the data, not just the job.
  * A green job can still deliver wrong data; this task is how we find out before the people who use it do.
  *   reads:  <catalog>.ops.run_log, .bronze.claims_raw, .silver.claims_quarantine
  *   writes: <catalog>.ops.health  (every check, every run)   and   <catalog>.ops.alerts (failed checks only)
  *   exits:  with an error when a CRITICAL check fails, so the job run fails and the failure is visible everywhere
  *           a failed run is (job page, run history, the Jobs API, the SQL alert on ops.alerts). */
object Monitor {

  /** One row per day: what the pipeline reported (latest run of that day) and the mean amount of the day's raw rows. */
  def profiles(runLog: DataFrame, bronze: DataFrame, silver: DataFrame): Seq[DayProfile] = {
    val latest = runLog.withColumn("n", row_number().over(Window.partitionBy("day").orderBy(col("finished_at").desc)))
      .filter(col("n") === 1).select("day", "read", "valid", "quarantined", "total_ms")
    val amounts = bronze.select(col("load_day"), expr(Transform.AmountRule).as("amount"))
      .filter(col("amount").isNotNull && col("amount") >= 0)
      .groupBy(col("load_day").cast("string").as("day")).agg(avg(col("amount").cast("double")).as("mean_amount"))
    val inSilver = silver.select(regexp_extract(col("source_file"), "(\\d{4}-\\d{2}-\\d{2})", 1).as("day"), col("amount"))   // 1.4.1
      .groupBy("day").agg(avg(col("amount").cast("double")).as("silver_mean"))
    latest.join(amounts, Seq("day"), "left").join(inSilver, Seq("day"), "left").collect().toSeq.map(r => DayProfile(r.getAs[String]("day"), r.getAs[Long]("read"),
      r.getAs[Long]("valid"), r.getAs[Long]("quarantined"), Option(r.getAs[java.lang.Double]("mean_amount")).map(_.doubleValue).getOrElse(0.0),
      r.getAs[Long]("total_ms"), Option(r.getAs[java.lang.Double]("silver_mean")).map(_.doubleValue))).sortBy(_.day)
  }

  def main(argv: Array[String]): Unit = {
    val a = Args.parse(argv); val spark = SparkSession.builder().getOrCreate(); import spark.implicits._
    Log.component = "monitor"
    val (cat, day) = (a("catalog"), a("day")); val runId = a.get("run_id").getOrElse("local")
    val ps = profiles(spark.table(s"$cat.ops.run_log"), spark.table(s"$cat.bronze.claims_raw"), spark.table(s"$cat.silver.claims"))
    val checks = Checks.all(day, ps)
    checks.foreach(c => Log("run" -> runId, "event" -> "check", "day" -> day, "check" -> c.name, "status" -> c.status,
      "observed" -> c.observed, "threshold" -> c.threshold, "detail" -> c.detail))
    val df = checks.map(c => (runId, day, c.name, c.severity, c.status, c.observed, c.threshold, c.detail)).toDF(
      "run_id", "day", "check_name", "severity", "status", "observed", "threshold", "detail").withColumn("checked_at", current_timestamp())
    df.write.mode("append").saveAsTable(s"$cat.ops.health")
    df.filter(col("status") =!= "OK").write.mode("append").saveAsTable(s"$cat.ops.alerts")
    val critical = checks.filter(c => !c.ok && c.severity == Checks.Critical)
    if (critical.nonEmpty) throw new IllegalStateException(s"monitor: ${critical.size} critical check(s) failed for $day: " +
      critical.map(c => s"${c.name} (${c.observed}; expected ${c.threshold})").mkString("; "))
  }
}
