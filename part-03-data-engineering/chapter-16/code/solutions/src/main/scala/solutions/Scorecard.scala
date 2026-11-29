package solutions

import dq._

/** Independent C: a quality scorecard per dimension and batch, from the metrics the pipeline recorded. */
object Scorecard {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("scorecard")
    spark.sql("""SELECT dimension,
                |       round(100 - sum(CASE WHEN batch = '2026-11-01' THEN failed_pct END), 2) AS b1_score,
                |       round(100 - sum(CASE WHEN batch = '2026-11-02' THEN failed_pct END), 2) AS b2_score
                |FROM dq.rule_metrics GROUP BY dimension ORDER BY b2_score""".stripMargin).show(false)
    println("score = 100 - the sum of failure percentages of that dimension's rules (a simple, explainable choice)")
    spark.sql("SELECT batch, count_if(status = 'PASS') AS pass, count_if(status = 'WARN') AS warn, count_if(status = 'FAIL') AS fail FROM dq.check_results GROUP BY batch ORDER BY batch").show(false)
    spark.stop()
  }
}
