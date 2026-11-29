package solutions

import lake.Common

/** Independent B: a DELETE is not an erasure until VACUUM removes the old files. On a copy of silver.customers. */
object EraseAndVacuum {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("erase-and-vacuum")
    spark.sql("CREATE DATABASE IF NOT EXISTS demo")
    spark.sql("DROP TABLE IF EXISTS demo.customers_copy")
    spark.sql("CREATE TABLE demo.customers_copy USING DELTA AS SELECT * FROM silver.customers VERSION AS OF 0")
    def find(v: String) = spark.sql(s"SELECT count(*) FROM demo.customers_copy $v WHERE customer_id = 'C01234'").first().getLong(0)
    println(s"before: ${find("")} row for C01234")
    spark.sql("DELETE FROM demo.customers_copy WHERE customer_id = 'C01234'")
    println(s"after DELETE: now ${find("")}, but VERSION AS OF 0 still has ${spark.sql("SELECT * FROM demo.customers_copy VERSION AS OF 0 WHERE customer_id = 'C01234'").count()}")
    spark.conf.set("spark.databricks.delta.retentionDurationCheck.enabled", "false")      // demo only: production keeps >= 7 days
    spark.sql("VACUUM demo.customers_copy RETAIN 0 HOURS").collect()
    val tt = scala.util.Try(spark.sql("SELECT name FROM demo.customers_copy VERSION AS OF 0 WHERE customer_id = 'C01234'").collect())
    println("after VACUUM, VERSION AS OF 0 -> " + tt.fold(e => "cannot be read: " + e.getMessage.linesIterator.next().take(60), r => s"${r.length} row"))
    spark.stop()
  }
}
