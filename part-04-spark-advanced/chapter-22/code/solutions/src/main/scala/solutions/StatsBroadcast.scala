package solutions

import opt.{Common, Metrics}
import org.apache.spark.sql.functions._

/** Independent B: statistics change the plan. The same join, before and after ANALYZE TABLE, with AQE off
  * so the choice is made by the planner from estimates alone. Uses the lake.* tables created by opt.Stats. */
object StatsBroadcast {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("stats-broadcast")
    spark.conf.set("spark.sql.adaptive.enabled", "false")
    spark.sql("DROP TABLE IF EXISTS lake.claims_copy")
    spark.table("lake.claims").write.saveAsTable("lake.claims_copy")                 // a fresh copy: no statistics yet
    val q = """SELECT c.category, count(*) AS n, sum(c.amount) AS paid
               FROM lake.claims c JOIN (SELECT member_id FROM lake.claims_copy WHERE amount > 2019.50) big
               ON c.member_id = big.member_id GROUP BY c.category"""
    def run(label: String): Seq[org.apache.spark.sql.Row] = {
      val df = spark.sql(q); val plan = df.queryExecution.executedPlan.toString
      val est = df.queryExecution.optimizedPlan.collectFirst {
        case f: org.apache.spark.sql.catalyst.plans.logical.Filter if f.condition.toString.contains("amount") => f.stats }.get   // the amount filter
      println(s"-- $label: estimated filtered side ${est.rowCount.map(r => f"$r%,d rows").getOrElse("? rows")}, ${Common.mb(est.sizeInBytes.toLong)}")
      Common.grep(plan, "BroadcastHashJoin", "SortMergeJoin")
      val (rows, r) = Metrics.measure(spark, label) { df.orderBy("category").collect().toSeq }
      Metrics.header(); Metrics.line(r); rows
    }
    val a = run("no statistics, CBO off")
    spark.sql("ANALYZE TABLE lake.claims_copy COMPUTE STATISTICS FOR COLUMNS member_id, amount")
    spark.conf.set("spark.sql.cbo.enabled", "true")
    val b = run("column statistics, CBO on")
    println(s"same answer: ${a == b}; the filter keeps ${spark.sql("SELECT count(*) FROM lake.claims_copy WHERE amount > 2019.50").first().getLong(0)} rows in reality")
    spark.stop()
  }
}
