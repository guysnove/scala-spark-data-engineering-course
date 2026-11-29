package lake

/** Subqueries and common table expressions (CTEs), including a recursive CTE. */
object SqlSubqueries {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("sql-subqueries", delta = false)
    Common.views(spark)
    import Common.sql
    println("-- 1. A scalar subquery: orders above the overall average")
    sql(spark, """SELECT count(*) AS above_average, (SELECT round(avg(amount), 2) FROM orders) AS average
                 |FROM orders
                 |WHERE amount > (SELECT avg(amount) FROM orders)""".stripMargin)
    println("-- 2. IN and NOT EXISTS")
    sql(spark, """SELECT count(*) AS business_customers_who_returned_something
                 |FROM customers
                 |WHERE segment = 'BUSINESS'
                 |  AND customer_id IN (SELECT customer_id FROM orders WHERE status = 'RETURNED')""".stripMargin)
    sql(spark, """SELECT count(*) AS never_ordered
                 |FROM customers c
                 |WHERE NOT EXISTS (SELECT 1 FROM orders o WHERE o.customer_id = c.customer_id)""".stripMargin)
    println("-- 3. A correlated subquery: each customer's largest order (first 3 customers)")
    sql(spark, """SELECT c.customer_id, c.country,
                 |       (SELECT max(o.amount) FROM orders o WHERE o.customer_id = c.customer_id) AS largest_order
                 |FROM customers c
                 |ORDER BY c.customer_id
                 |LIMIT 3""".stripMargin)
    println("-- 4. CTEs: name each step, read top to bottom")
    sql(spark, """WITH delivered AS (
                 |  SELECT customer_id, amount FROM orders WHERE status = 'DELIVERED'
                 |),
                 |per_customer AS (
                 |  SELECT customer_id, count(*) AS orders, sum(amount) AS spent FROM delivered GROUP BY customer_id
                 |),
                 |tiers AS (
                 |  SELECT *, CASE WHEN spent >= 20000 THEN 'GOLD' WHEN spent >= 15000 THEN 'SILVER' ELSE 'BRONZE' END AS tier
                 |  FROM per_customer
                 |)
                 |SELECT tier, count(*) AS customers, round(avg(spent), 2) AS avg_spent, min(spent) AS min_spent
                 |FROM tiers GROUP BY tier ORDER BY min_spent DESC""".stripMargin)
    println("-- 5. A recursive CTE: a calendar from 28 Oct to 2 Nov 2026, including days with no orders")
    sql(spark, """WITH RECURSIVE days(d) AS (
                 |  SELECT DATE'2026-10-28'
                 |  UNION ALL
                 |  SELECT d + 1 FROM days WHERE d < DATE'2026-11-02'
                 |)
                 |SELECT d AS day, count(o.order_id) AS orders
                 |FROM days LEFT JOIN orders o ON to_date(o.order_ts) = d
                 |GROUP BY d ORDER BY d""".stripMargin)
    spark.stop()
  }
}
