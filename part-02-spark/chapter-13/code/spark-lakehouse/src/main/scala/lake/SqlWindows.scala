package lake

/** Window functions in SQL: ranking, running totals, LAG, share of a total, NTILE. */
object SqlWindows {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("sql-windows", delta = false)
    Common.views(spark)
    import Common.sql
    println("-- 1. Ranking: top 3 countries by revenue in each year")
    sql(spark, """WITH revenue AS (
                 |  SELECT year(o.order_ts) AS year, c.country, sum(o.amount) AS revenue
                 |  FROM orders o JOIN customers c ON c.customer_id = o.customer_id
                 |  WHERE o.status = 'DELIVERED' GROUP BY 1, 2
                 |)
                 |SELECT year, country, revenue,
                 |       rank() OVER (PARTITION BY year ORDER BY revenue DESC) AS rnk
                 |FROM revenue
                 |QUALIFY rnk <= 3
                 |ORDER BY year, rnk""".stripMargin)
    println("-- 2. Monthly revenue: running total for the year, change from the previous month, share of the year")
    sql(spark, """WITH monthly AS (
                 |  SELECT year(order_ts) AS year, month(order_ts) AS month, sum(amount) AS revenue
                 |  FROM orders WHERE status = 'DELIVERED' GROUP BY 1, 2
                 |)
                 |SELECT year, month, revenue,
                 |       sum(revenue) OVER (PARTITION BY year ORDER BY month ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW) AS ytd,
                 |       revenue - lag(revenue) OVER (ORDER BY year, month) AS vs_prev_month,
                 |       round(100 * revenue / sum(revenue) OVER (PARTITION BY year), 2) AS pct_of_year
                 |FROM monthly ORDER BY year, month""".stripMargin, 8)
    println("-- 3. NTILE: split customers into 4 groups by spend")
    sql(spark, """WITH spend AS (SELECT customer_id, sum(amount) AS spent FROM orders GROUP BY customer_id)
                 |SELECT quartile, count(*) AS customers, min(spent) AS from_spent, max(spent) AS to_spent
                 |FROM (SELECT *, ntile(4) OVER (ORDER BY spent DESC) AS quartile FROM spend)
                 |GROUP BY quartile ORDER BY quartile""".stripMargin)
    println("-- 4. A named WINDOW, reused")
    sql(spark, """SELECT order_id, customer_id, to_date(order_ts) AS day, amount,
                 |       row_number() OVER w AS nth_order,
                 |       lag(to_date(order_ts)) OVER w AS previous_order_day
                 |FROM orders WHERE customer_id = 'C00001'
                 |WINDOW w AS (PARTITION BY customer_id ORDER BY order_ts)
                 |ORDER BY order_ts LIMIT 5""".stripMargin)
    spark.stop()
  }
}
