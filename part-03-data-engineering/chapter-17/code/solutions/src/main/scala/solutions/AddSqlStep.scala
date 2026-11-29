package solutions

import etl._

/** Guided 4: a new gold table from configuration only, using the GoldSql step: payer mix per day. */
object AddSqlStep {
  def main(args: Array[String]): Unit = {
    val base = Config.load()
    val step = StepConf("gold_payer_mix", "gold", "etl.steps.GoldSql", "gold.payer_mix", Seq("silver_dispensing"),
      Map("sql" -> """SELECT event_date, payer, count(*) AS transactions, sum(amount) AS revenue,
                     |       round(100 * sum(amount) / sum(sum(amount)) OVER (PARTITION BY event_date), 1) AS revenue_pct
                     |FROM changed_dispensing GROUP BY event_date, payer""".stripMargin), Map.empty, "payer mix per day")
    val conf = base.copy(steps = base.steps :+ step)          // in practice: one more entry in conf/pipeline.json
    val spark = Common.session("add-sql-step")
    Pipeline.run(spark, conf, Seq("2026-11-01", "2026-11-02"), force = false)
    spark.sql("SELECT event_date, payer, transactions, revenue, revenue_pct FROM gold.payer_mix ORDER BY event_date, payer").show(false)
    spark.stop()
  }
}
