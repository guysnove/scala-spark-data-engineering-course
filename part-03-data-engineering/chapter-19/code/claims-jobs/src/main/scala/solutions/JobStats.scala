package solutions

import orch.Common

/** Independent B: monitoring from the jobs' own records. Which job is slowest, how often do jobs need a retry, and
  * how much of each run is waiting rather than working? */
object JobStats {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("job-stats")
    println("-- per job: runs, failures, retries, and time")
    spark.sql("""SELECT job, count(*) AS runs, count_if(status = 'FAILED') AS failed, count_if(attempt <> '1') AS retried_attempts,
                |       round(avg(seconds), 1) AS avg_s, round(max(seconds), 1) AS max_s
                |FROM ops.job_runs GROUP BY job ORDER BY avg_s DESC""".stripMargin).show(false)
    println("-- per file date: total job time, and the last status of each stage")
    spark.sql("""SELECT date, round(sum(seconds), 0) AS job_seconds, max_by(status, finished_at) AS last_status, count(*) AS job_runs
                |FROM ops.job_runs GROUP BY date ORDER BY date""".stripMargin).show(false)
    spark.stop()
  }
}
