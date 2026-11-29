package lake

/** Joins and aggregations in SQL: INNER / LEFT JOIN, GROUP BY, HAVING, ROLLUP, GROUPING SETS, PIVOT. */
object SqlJoins {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("sql-joins", delta = false)
    Common.views(spark)
    import Common.sql
    println("-- 1. INNER JOIN: each order line with its product")
    sql(spark, """SELECT l.order_id, l.line_no, p.name, p.category, l.qty, l.unit_price, l.qty * l.unit_price AS line_total
                 |FROM order_lines l
                 |JOIN products p ON p.product_id = l.product_id
                 |WHERE l.order_id = 'O0000004'""".stripMargin)
    println("-- 2. GROUP BY with aggregates, HAVING filters groups")
    sql(spark, """SELECT c.country, count(*) AS orders, sum(o.amount) AS revenue, round(avg(o.amount), 2) AS avg_order
                 |FROM orders o
                 |JOIN customers c ON c.customer_id = o.customer_id
                 |WHERE o.status NOT IN ('CANCELLED', 'RETURNED')
                 |GROUP BY c.country
                 |HAVING sum(o.amount) > 70000000
                 |ORDER BY revenue DESC""".stripMargin)
    println("-- 3. LEFT JOIN + IS NULL: customers with no orders")
    sql(spark, """SELECT count(*) AS customers_without_orders
                 |FROM customers c
                 |LEFT JOIN orders o ON o.customer_id = c.customer_id
                 |WHERE o.order_id IS NULL""".stripMargin)
    println("-- 4. Three tables: revenue by category and year")
    sql(spark, """SELECT p.category, year(o.order_ts) AS year, sum(l.qty * l.unit_price) AS revenue
                 |FROM order_lines l
                 |JOIN orders o   ON o.order_id = l.order_id
                 |JOIN products p ON p.product_id = l.product_id
                 |WHERE o.status = 'DELIVERED'
                 |GROUP BY p.category, year(o.order_ts)
                 |ORDER BY p.category, year""".stripMargin, 12)
    println("-- 5. ROLLUP: subtotals per channel and a grand total")
    sql(spark, """SELECT channel, status, count(*) AS orders, grouping(status) AS is_subtotal
                 |FROM orders
                 |WHERE status IN ('CANCELLED', 'RETURNED')
                 |GROUP BY ROLLUP (channel, status)
                 |ORDER BY channel NULLS LAST, status NULLS LAST""".stripMargin)
    println("-- 6. PIVOT: one column per channel")
    sql(spark, """SELECT * FROM (SELECT year(order_ts) AS year, channel, amount FROM orders)
                 |PIVOT (sum(amount) FOR channel IN ('WEB', 'APP', 'STORE'))
                 |ORDER BY year""".stripMargin)
    spark.stop()
  }
}
