package solutions

import ingest._

/** Independent A: a watermark can't see deletes. Compare the source's current KEYS (cheap) with bronze, and record soft deletes. */
object DetectDeletes {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("detect-deletes")
    val keys = spark.read.format("jdbc").option("url", Secrets.jdbcUrl).option("user", Secrets.get("DB_USER")).option("password", Secrets.get("DB_PASSWORD"))
      .option("query", "SELECT customer_id FROM customers").load().toDF("customer_id")
    keys.createOrReplaceTempView("source_keys")
    val deleted = spark.sql("SELECT DISTINCT b.customer_id FROM bronze.customers b LEFT ANTI JOIN source_keys s ON s.customer_id = b.customer_id")
    println(s"keys in source: ${keys.count()}, distinct keys in bronze: ${spark.sql("SELECT count(DISTINCT customer_id) FROM bronze.customers").first().getLong(0)}, deleted at source: ${deleted.count()}")
    deleted.orderBy("customer_id").show(false)
    spark.sql("CREATE TABLE IF NOT EXISTS ops.deleted_keys (source STRING, key STRING, detected_at TIMESTAMP) USING DELTA")
    deleted.createOrReplaceTempView("deleted")
    spark.sql("""MERGE INTO ops.deleted_keys t USING (SELECT 'customers' AS source, customer_id AS key FROM deleted) s
                |ON t.source = s.source AND t.key = s.key
                |WHEN NOT MATCHED THEN INSERT (source, key, detected_at) VALUES (s.source, s.key, current_timestamp())""".stripMargin).show()
    spark.stop()
  }
}
