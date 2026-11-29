package ingest

/** Change Data Capture, two ways. A high-watermark query can't see deletes. A change feed records every insert, update and delete:
  * here Delta's Change Data Feed on a Delta copy of the source table, applied downstream with MERGE. */
object ChangeDataFeed {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("change-data-feed")
    spark.sql("CREATE DATABASE IF NOT EXISTS demo")
    spark.sql("DROP TABLE IF EXISTS demo.customers_src"); spark.sql("DROP TABLE IF EXISTS demo.customers_copy")
    spark.sql("""CREATE TABLE demo.customers_src (customer_id STRING, country STRING, updated_at TIMESTAMP) USING DELTA
                |TBLPROPERTIES ('delta.enableChangeDataFeed' = 'true')""".stripMargin)
    spark.sql("INSERT INTO demo.customers_src SELECT format_string('C%04d', id), 'UK', TIMESTAMP'2026-10-01 09:00:00' FROM range(1, 11)")
    spark.sql("CREATE TABLE demo.customers_copy USING DELTA AS SELECT * FROM demo.customers_src")      // downstream copy, in sync at version 1
    println("-- the source changes: 2 updates, 1 insert, 1 delete")
    spark.sql("UPDATE demo.customers_src SET country = 'Ireland', updated_at = TIMESTAMP'2026-11-06 10:00:00' WHERE customer_id IN ('C0002', 'C0003')")
    spark.sql("INSERT INTO demo.customers_src VALUES ('C0011', 'Poland', TIMESTAMP'2026-11-06 11:00:00')")
    spark.sql("DELETE FROM demo.customers_src WHERE customer_id = 'C0010'")
    println("-- a high-watermark query sees:")
    spark.sql("SELECT customer_id, country, updated_at FROM demo.customers_src WHERE updated_at > TIMESTAMP'2026-10-01 09:00:00' ORDER BY customer_id").show(false)
    println("-- the change feed since version 2 (table_changes) sees:")
    spark.sql("SELECT customer_id, country, _change_type, _commit_version FROM table_changes('demo.customers_src', 2) ORDER BY _commit_version, customer_id, _change_type").show(false)
    println("-- apply the feed downstream: latest change per key, then MERGE (delete, update, insert)")
    spark.sql("""MERGE INTO demo.customers_copy t
                |USING (SELECT * FROM table_changes('demo.customers_src', 2) WHERE _change_type <> 'update_preimage'
                |       QUALIFY row_number() OVER (PARTITION BY customer_id ORDER BY _commit_version DESC) = 1) s
                |ON t.customer_id = s.customer_id
                |WHEN MATCHED AND s._change_type = 'delete' THEN DELETE
                |WHEN MATCHED THEN UPDATE SET t.country = s.country, t.updated_at = s.updated_at
                |WHEN NOT MATCHED AND s._change_type <> 'delete' THEN INSERT (customer_id, country, updated_at) VALUES (s.customer_id, s.country, s.updated_at)""".stripMargin).show()
    println("-- source and copy agree: " + (spark.sql("SELECT * FROM demo.customers_src EXCEPT SELECT * FROM demo.customers_copy").count() == 0 &&
      spark.sql("SELECT * FROM demo.customers_copy EXCEPT SELECT * FROM demo.customers_src").count() == 0) + s" (${spark.table("demo.customers_copy").count()} rows each)")
    spark.stop()
  }
}
