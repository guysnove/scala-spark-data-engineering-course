package solutions

import lake.Common

/** Independent A: with time travel, compare silver.orders after the first daily load with now: which status changes happened? */
object StatusTransitions {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("status-transitions")
    val first = spark.sql("DESCRIBE HISTORY silver.orders").filter("userMetadata = 'daily load 2026-11-01'").select("version").first().getLong(0)
    println(s"first daily load: version $first")
    spark.sql(
      s"""SELECT b.status AS was, n.status AS now, count(*) AS orders
         |FROM silver.orders VERSION AS OF $first b
         |JOIN silver.orders n ON n.order_id = b.order_id
         |WHERE b.status <> n.status
         |GROUP BY 1, 2 ORDER BY orders DESC""".stripMargin).show()
    spark.sql(s"""SELECT count(*) AS orders_added_since FROM silver.orders n
                 |WHERE NOT EXISTS (SELECT 1 FROM silver.orders VERSION AS OF $first b WHERE b.order_id = n.order_id)""".stripMargin).show()
    spark.stop()
  }
}
