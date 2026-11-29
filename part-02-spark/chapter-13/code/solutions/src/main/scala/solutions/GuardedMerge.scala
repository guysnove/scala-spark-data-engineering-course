package solutions

import lake.Common
import scala.util.Try

/** Independent C: a CHECK constraint rejects a whole MERGE (atomic). Quarantine the bad rows first, then merge the rest. */
object GuardedMerge {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("guarded-merge")
    spark.sql("CREATE DATABASE IF NOT EXISTS demo")
    spark.sql("DROP TABLE IF EXISTS demo.orders_guarded")
    spark.sql("CREATE TABLE demo.orders_guarded USING DELTA AS SELECT * FROM parquet.`data/history/orders` WHERE order_ts >= TIMESTAMP'2026-10-01'")
    spark.sql("ALTER TABLE demo.orders_guarded ADD CONSTRAINT positive_amount CHECK (amount > 0)")
    // today's batch: 1,000 new orders, 3 of them with a negative amount
    spark.sql("""CREATE OR REPLACE TEMP VIEW batch AS
                |SELECT format_string('N%07d', id) AS order_id, 'C00001' AS customer_id, TIMESTAMP'2026-11-04 09:00:00' AS order_ts,
                |       'PLACED' AS status, 'WEB' AS channel, CAST(CASE WHEN id IN (10, 20, 30) THEN -5 ELSE 25 END AS DECIMAL(12,2)) AS amount,
                |       TIMESTAMP'2026-11-04 09:00:00' AS updated_at
                |FROM range(1, 1001)""".stripMargin)
    val merge = (src: String) => s"MERGE INTO demo.orders_guarded t USING $src s ON t.order_id = s.order_id WHEN NOT MATCHED THEN INSERT *"
    val before = spark.table("demo.orders_guarded").count()
    println("MERGE the whole batch -> " + Try(spark.sql(merge("batch")).collect()).fold(e => "REJECTED: " + e.getMessage.linesIterator.next().take(80), _ => "ok"))
    println(s"rows added: ${spark.table("demo.orders_guarded").count() - before} (all or nothing)")
    spark.sql("CREATE OR REPLACE TEMP VIEW bad AS SELECT *, 'amount must be > 0' AS reason FROM batch WHERE NOT (amount > 0) OR amount IS NULL")
    spark.table("bad").write.format("delta").mode("overwrite").saveAsTable("demo.orders_quarantine")
    spark.sql(merge("(SELECT * FROM batch WHERE amount > 0)")).show()
    println(s"rows added: ${spark.table("demo.orders_guarded").count() - before}; quarantined: ${spark.table("demo.orders_quarantine").count()}")
    spark.stop()
  }
}
