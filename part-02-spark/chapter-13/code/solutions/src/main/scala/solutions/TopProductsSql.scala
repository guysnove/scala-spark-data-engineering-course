package solutions

import lake.Common
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._

/** Guided 4: a DataFrame query rewritten in SQL (CTE + QUALIFY). Same answer? Same plan? */
object TopProductsSql {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("top-products-sql", delta = false)
    Common.views(spark)
    // the DataFrame version
    val revenue = spark.table("order_lines").join(spark.table("orders").filter(year(col("order_ts")) === 2026 && col("status") === "DELIVERED"), "order_id")
      .join(spark.table("products"), "product_id")
      .groupBy("category", "product_id", "name").agg(sum(col("qty") * col("unit_price")).as("revenue"))
    val df = revenue.withColumn("rnk", dense_rank().over(Window.partitionBy("category").orderBy(col("revenue").desc))).filter(col("rnk") <= 2)
    // the SQL version
    val sqlDf = spark.sql(
      """WITH revenue AS (
        |  SELECT p.category, l.product_id, p.name, sum(l.qty * l.unit_price) AS revenue
        |  FROM order_lines l
        |  JOIN orders o   ON o.order_id = l.order_id AND year(o.order_ts) = 2026 AND o.status = 'DELIVERED'
        |  JOIN products p ON p.product_id = l.product_id
        |  GROUP BY p.category, l.product_id, p.name
        |)
        |SELECT *, dense_rank() OVER (PARTITION BY category ORDER BY revenue DESC) AS rnk
        |FROM revenue
        |QUALIFY rnk <= 2""".stripMargin)
    sqlDf.orderBy("category", "rnk").show(false)
    val same = df.select("category", "product_id", "revenue", "rnk").orderBy("category", "rnk").collect().toSeq ==
      sqlDf.select("category", "product_id", "revenue", "rnk").orderBy("category", "rnk").collect().toSeq
    println(s"same answer: $same")
    def ops(d: org.apache.spark.sql.DataFrame) = d.queryExecution.executedPlan.toString.linesIterator.map(_.trim.replaceAll("[ (#\\[].*", "")).mkString(" ")
    println(s"same physical operators: ${ops(df) == ops(sqlDf)}")
    spark.stop()
  }
}
