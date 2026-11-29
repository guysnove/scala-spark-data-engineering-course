package lake

import org.apache.spark.sql.functions._

/** The same question in SQL and with the DataFrame API: one optimizer, one plan. Plus reading physical plans. */
object SqlVsDataFrame {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("sql-vs-dataframe", delta = false)
    Common.views(spark)
    val viaSql = spark.sql(
      """SELECT c.country, sum(o.amount) AS revenue
        |FROM orders o JOIN customers c ON c.customer_id = o.customer_id
        |WHERE o.status = 'DELIVERED' AND o.order_ts >= TIMESTAMP'2026-01-01'
        |GROUP BY c.country""".stripMargin)
    val viaDf = spark.table("orders").as("o")
      .filter(col("status") === "DELIVERED" && col("order_ts") >= lit("2026-01-01").cast("timestamp"))
      .join(spark.table("customers").as("c"), "customer_id")
      .groupBy("country").agg(sum("amount").as("revenue"))
    def strip(p: String) = p.replaceAll("#\\d+", "").replaceAll("\\[plan_id=\\d+\\]", "")
    val (a, b) = (viaSql.queryExecution.optimizedPlan.toString, viaDf.queryExecution.optimizedPlan.toString)
    println(s"optimized plans identical (ignoring column ids): ${strip(a) == strip(b)}")
    println(s"same answer: ${viaSql.orderBy("country").collect().toSeq == viaDf.orderBy("country").collect().toSeq}")
    println("\n-- mix them: a DataFrame becomes a view, SQL output is a DataFrame")
    viaDf.createOrReplaceTempView("revenue_2026")
    spark.sql("SELECT * FROM revenue_2026 ORDER BY revenue DESC").limit(3).withColumn("revenue_m", round(col("revenue") / 1e6, 2)).show()
    println("-- EXPLAIN FORMATTED: the physical plan, one numbered operator per step")
    spark.sql("EXPLAIN FORMATTED " +
      """SELECT c.country, sum(o.amount) AS revenue
        |FROM orders o JOIN customers c ON c.customer_id = o.customer_id
        |WHERE o.status = 'DELIVERED' AND o.order_ts >= TIMESTAMP'2026-01-01'
        |GROUP BY c.country""".stripMargin).collect().foreach(r => println(r.getString(0)))
    spark.stop()
  }
}
