package solutions

import etl._

/** Independent A: error handling. Run a batch date whose file hasn't arrived: bronze fails, everything downstream of it
  * is BLOCKED, independent steps still run, and the run reports failure (exit code 1 from the command line). */
object MissingFile {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("missing-file")
    val ok = Pipeline.run(spark, Config.load(), Seq("2026-11-08"), force = false)
    println(s"run returned ok = $ok")
    spark.sql("SELECT step, status, message FROM ops.step_runs WHERE batch_date = '2026-11-08' ORDER BY finished_at").show(false)
    spark.stop()
  }
}
