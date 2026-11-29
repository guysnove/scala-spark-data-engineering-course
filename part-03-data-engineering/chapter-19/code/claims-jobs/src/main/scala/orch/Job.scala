package orch

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

/** What every job has in common: a date parameter, a Spark session, a record in ops.job_runs, and an exit code the
  * orchestrator understands (0 = success, anything else = failure). Airflow passes its run id and try number as
  * environment variables (AIRFLOW_CTX_DAG_RUN_ID, AIRFLOW_CTX_TRY_NUMBER); outside Airflow they're "manual". */
abstract class Job(val name: String) {
  def run(spark: SparkSession, date: String, args: List[String]): String       // returns a one-line summary

  def main(args: Array[String]): Unit = {
    val date = args.headOption.getOrElse { System.err.println(s"usage: $name <yyyy-MM-dd> [options]"); sys.exit(2) }
    val spark = Common.session(name)
    Seq("bronze", "silver", "gold", "ops").foreach(db => spark.sql(s"CREATE DATABASE IF NOT EXISTS $db"))
    val (runId, attempt) = (sys.env.getOrElse("AIRFLOW_CTX_DAG_RUN_ID", "manual"), sys.env.getOrElse("AIRFLOW_CTX_TRY_NUMBER", "1"))
    val t0 = System.nanoTime()
    val (status, summary, code) = try { val s = run(spark, date, args.toList.tail); ("SUCCEEDED", s, 0) }
      catch { case e: Exception => ("FAILED", s"${e.getClass.getSimpleName}: ${e.getMessage.linesIterator.next().take(150)}", 1) }
    val secs = (System.nanoTime() - t0) / 1e9
    import spark.implicits._
    Seq((name, date, runId, attempt, status, secs, summary)).toDF("job", "date", "airflow_run_id", "attempt", "status", "seconds", "summary")
      .withColumn("finished_at", current_timestamp()).write.format("delta").mode("append").saveAsTable("ops.job_runs")
    println(f"[$name $date] $status in $secs%.1f s: $summary")
    spark.stop()
    sys.exit(code)
  }
}
