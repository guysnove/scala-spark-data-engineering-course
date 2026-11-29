package lake

/** Useful SQL functions and newer syntax: CASE, dates, strings, arrays with lambdas, FILTER, QUALIFY, the |> pipe, parameters. */
object SqlFunctions {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("sql-functions", delta = false)
    Common.views(spark)
    import Common.sql
    println("-- 1. CASE, dates and strings")
    sql(spark, """SELECT order_id,
                 |       date_format(order_ts, 'yyyy-MM') AS month,
                 |       dayname(order_ts) AS weekday,
                 |       datediff(DATE'2026-11-01', to_date(order_ts)) AS age_days,
                 |       CASE WHEN amount >= 1000 THEN 'large' WHEN amount >= 300 THEN 'medium' ELSE 'small' END AS size,
                 |       lower(channel) || '-' || lpad(right(order_id, 3), 5, '0') AS code
                 |FROM orders WHERE order_id IN ('O0000001', 'O0500000', 'O1000000')""".stripMargin)
    println("-- 2. Arrays with lambda functions: collect, then transform / filter / aggregate inside the array")
    sql(spark, """WITH baskets AS (
                 |  SELECT order_id, collect_list(qty * unit_price) AS line_totals FROM order_lines
                 |  WHERE order_id IN ('O0000003', 'O0000004') GROUP BY order_id
                 |)
                 |SELECT order_id, line_totals,
                 |       transform(line_totals, x -> round(x * 0.9, 2))     AS discounted,
                 |       filter(line_totals, x -> x > 200)                  AS big_lines,
                 |       aggregate(line_totals, 0D, (acc, x) -> acc + x)    AS total
                 |FROM baskets ORDER BY order_id""".stripMargin)
    println("-- 3. Conditional aggregation with FILTER")
    sql(spark, """SELECT year(order_ts) AS year,
                 |       count(*) AS orders,
                 |       count(*) FILTER (WHERE status = 'RETURNED') AS returned,
                 |       round(100.0 * count(*) FILTER (WHERE status = 'RETURNED') / count(*), 2) AS returned_pct
                 |FROM orders GROUP BY year(order_ts) ORDER BY year""".stripMargin)
    println("-- 4. QUALIFY filters on a window function, without a subquery: the 2 largest orders per channel")
    sql(spark, """SELECT channel, order_id, amount
                 |FROM orders
                 |QUALIFY row_number() OVER (PARTITION BY channel ORDER BY amount DESC, order_id) <= 2
                 |ORDER BY channel, amount DESC""".stripMargin)
    println("-- 5. SQL pipe syntax (Spark 4): each step reads top to bottom")
    sql(spark, """FROM orders
                 ||> WHERE status = 'DELIVERED'
                 ||> AGGREGATE count(*) AS orders, sum(amount) AS revenue GROUP BY channel
                 ||> ORDER BY revenue DESC""".stripMargin)
    println("-- 6. Parameters: values are passed separately, never glued into the SQL text")
    val country = "Ireland'; DROP TABLE customers; --"        // hostile input is just a value that matches nothing
    spark.sql("SELECT count(*) AS matches FROM customers WHERE country = :country", Map[String, Any]("country" -> country)).show()
    spark.sql("SELECT count(*) AS matches FROM customers WHERE country = :country AND segment = :seg",
      Map[String, Any]("country" -> "Ireland", "seg" -> "BUSINESS")).show()
    spark.stop()
  }
}
