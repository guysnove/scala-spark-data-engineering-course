package lake

/** Table history and time travel: DESCRIBE HISTORY, VERSION AS OF, TIMESTAMP AS OF, comparing versions, RESTORE. */
object DeltaHistory {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("delta-history")
    spark.sql("CREATE DATABASE IF NOT EXISTS demo")
    spark.sql("DROP TABLE IF EXISTS demo.orders_tt")
    spark.sql("CREATE TABLE demo.orders_tt USING DELTA AS SELECT * FROM parquet.`data/history/orders` WHERE order_ts >= TIMESTAMP'2026-10-01'")
    spark.sql("UPDATE demo.orders_tt SET status = 'DELIVERED' WHERE status = 'SHIPPED' AND order_ts < TIMESTAMP'2026-10-15'")
    Thread.sleep(2000)
    val beforeMistake = spark.sql("SELECT current_timestamp()").first().getTimestamp(0)
    Thread.sleep(2000)
    spark.sql("DELETE FROM demo.orders_tt WHERE channel = 'STORE'")      // a mistake: meant to delete only test orders
    spark.sql("INSERT INTO demo.orders_tt SELECT * FROM demo.orders_tt VERSION AS OF 0 WHERE order_id = 'O1000000'")

    println("-- DESCRIBE HISTORY: every change, who/what/when, with metrics")
    spark.sql("DESCRIBE HISTORY demo.orders_tt").selectExpr("version", "date_format(timestamp, 'HH:mm:ss') AS time", "operation",
      "operationParameters['predicate'] AS predicate", "operationMetrics['numOutputRows'] AS out_rows", "operationMetrics['numUpdatedRows'] AS updated",
      "operationMetrics['numDeletedRows'] AS deleted").show(false)

    println("-- VERSION AS OF and TIMESTAMP AS OF: read the table as it was")
    spark.sql(s"""SELECT 'now' AS as_of, count(*) AS orders, count_if(channel = 'STORE') AS store_orders FROM demo.orders_tt
                 |UNION ALL SELECT 'version 0', count(*), count_if(channel = 'STORE') FROM demo.orders_tt VERSION AS OF 0
                 |UNION ALL SELECT 'version 1', count(*), count_if(channel = 'STORE') FROM demo.orders_tt VERSION AS OF 1
                 |UNION ALL SELECT 'timestamp $beforeMistake', count(*), count_if(channel = 'STORE') FROM demo.orders_tt TIMESTAMP AS OF '$beforeMistake'""".stripMargin).show(false)

    println("-- what changed between version 0 and version 1? (EXCEPT)")
    spark.sql("""SELECT order_id, status FROM demo.orders_tt VERSION AS OF 1
                |EXCEPT SELECT order_id, status FROM demo.orders_tt VERSION AS OF 0""".stripMargin)
      .groupBy("status").count().show()

    println("-- RESTORE the table to version 1, before the mistake")
    spark.sql("RESTORE TABLE demo.orders_tt TO VERSION AS OF 1").show(false)
    spark.sql("SELECT count(*) AS orders, count_if(channel = 'STORE') AS store_orders FROM demo.orders_tt").show()
    spark.sql("DESCRIBE HISTORY demo.orders_tt").select("version", "operation").show(false)
    spark.stop()
  }
}
