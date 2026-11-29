package lake

/** SQL from the beginning: temporary views, SELECT, WHERE, ORDER BY, LIMIT, DISTINCT, expressions, NULL. */
object SqlBasics {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("sql-basics", delta = false)
    Common.views(spark)                                        // DataFrames registered as views: customers, products, orders, order_lines
    import Common.sql
    println("-- 1. SELECT columns FROM a table, LIMIT the rows")
    sql(spark, "SELECT order_id, customer_id, order_ts, status, amount FROM orders LIMIT 5")
    println("-- 2. WHERE filters rows; ORDER BY sorts them")
    sql(spark, """SELECT order_id, status, amount
                 |FROM orders
                 |WHERE status = 'RETURNED' AND amount > 800
                 |ORDER BY amount DESC
                 |LIMIT 5""".stripMargin)
    println("-- 3. Expressions and aliases; IN, BETWEEN, LIKE")
    sql(spark, """SELECT product_id, name, category, price,
                 |       round(price * 1.2, 2) AS price_with_vat
                 |FROM products
                 |WHERE category IN ('Books', 'Toys') AND price BETWEEN 100 AND 110 AND name LIKE 'Product 1%'
                 |ORDER BY price""".stripMargin)
    println("-- 4. DISTINCT, and counting")
    sql(spark, "SELECT DISTINCT country FROM customers ORDER BY country")
    sql(spark, "SELECT count(*) AS orders, count(DISTINCT customer_id) AS customers_who_ordered FROM orders")
    println("-- 5. NULL: = NULL is never true; use IS NULL")
    sql(spark, """SELECT (SELECT count(*) FROM range(3) WHERE NULL = NULL)  AS equals_null,
                 |       (SELECT count(*) FROM range(3) WHERE NULL IS NULL) AS is_null,
                 |       NULL + 1 AS null_plus_one, coalesce(NULL, 'default') AS coalesced""".stripMargin)
    println("-- 6. What is a view? Just a name for a query")
    spark.sql("CREATE OR REPLACE TEMP VIEW big_returns AS SELECT * FROM orders WHERE status = 'RETURNED' AND amount > 800")
    sql(spark, "SELECT count(*) AS big_returns FROM big_returns")
    sql(spark, "SHOW VIEWS")
    spark.stop()
  }
}
