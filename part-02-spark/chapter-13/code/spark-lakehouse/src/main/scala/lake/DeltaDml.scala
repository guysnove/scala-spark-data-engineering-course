package lake

/** UPDATE, DELETE and MERGE on a Delta table, with the metrics Delta records for each. Copy-on-write vs deletion vectors. */
object DeltaDml {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("delta-dml")
    spark.sql("CREATE DATABASE IF NOT EXISTS demo")
    spark.sql("DROP TABLE IF EXISTS demo.orders_dml")
    spark.sql("CREATE TABLE demo.orders_dml USING DELTA AS SELECT * FROM parquet.`data/history/orders`")
    def files() = spark.sql("DESCRIBE DETAIL demo.orders_dml").first().getAs[Long]("numFiles")
    def last(keys: String*): Unit = {
      val m = spark.sql("DESCRIBE HISTORY demo.orders_dml LIMIT 1").first().getAs[scala.collection.Map[String, String]]("operationMetrics")
      println("   " + keys.map(k => s"$k=${m.getOrElse(k, "-")}").mkString("  ") + s"   files in table: ${files()}")
    }
    println(s"start: ${spark.table("demo.orders_dml").count()} rows in ${files()} files")

    println("\n-- UPDATE: old PLACED orders become CANCELLED")
    Common.time("UPDATE")(spark.sql("UPDATE demo.orders_dml SET status = 'CANCELLED', updated_at = TIMESTAMP'2026-11-01 00:00:00' WHERE status = 'PLACED' AND order_ts < TIMESTAMP'2026-06-01'"))
    last("numUpdatedRows", "numCopiedRows", "numRemovedFiles", "numAddedFiles")

    println("\n-- DELETE: cancelled orders from January 2025")
    Common.time("DELETE")(spark.sql("DELETE FROM demo.orders_dml WHERE status = 'CANCELLED' AND order_ts < TIMESTAMP'2025-02-01'"))
    last("numDeletedRows", "numCopiedRows", "numRemovedFiles", "numAddedFiles")

    println("\n-- MERGE: day 1's changes (latest change per order) into the table")
    spark.read.json("data/changes/2026-11-01").createOrReplaceTempView("changes_raw")
    spark.sql("""CREATE OR REPLACE TEMP VIEW changes AS
                |SELECT order_id, customer_id, status, CAST(amount AS DECIMAL(12,2)) AS amount, channel, CAST(changed_at AS TIMESTAMP) AS changed_at
                |FROM changes_raw
                |QUALIFY row_number() OVER (PARTITION BY order_id ORDER BY changed_at DESC) = 1""".stripMargin)
    Common.time("MERGE")(spark.sql(
      """MERGE INTO demo.orders_dml AS t
        |USING changes AS s
        |ON t.order_id = s.order_id
        |WHEN MATCHED AND s.changed_at > t.updated_at THEN
        |  UPDATE SET t.status = s.status, t.updated_at = s.changed_at
        |WHEN NOT MATCHED THEN
        |  INSERT (order_id, customer_id, order_ts, status, channel, amount, updated_at)
        |  VALUES (s.order_id, s.customer_id, s.changed_at, s.status, s.channel, s.amount, s.changed_at)""".stripMargin).show())
    last("numSourceRows", "numTargetRowsInserted", "numTargetRowsUpdated", "numTargetRowsCopied", "numTargetFilesRemoved", "numTargetFilesAdded")

    println("\n-- deletion vectors: mark rows as deleted instead of rewriting files")
    spark.sql("ALTER TABLE demo.orders_dml SET TBLPROPERTIES ('delta.enableDeletionVectors' = 'true')")
    Common.time("DELETE with deletion vectors")(spark.sql("DELETE FROM demo.orders_dml WHERE status = 'CANCELLED' AND order_ts < TIMESTAMP'2025-03-01'"))
    last("numDeletedRows", "numCopiedRows", "numDeletionVectorsAdded", "numRemovedFiles", "numAddedFiles")
    spark.sql("SELECT status, count(*) AS orders FROM demo.orders_dml GROUP BY status ORDER BY status").show()
    spark.stop()
  }
}
