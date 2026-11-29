package solutions

import ingest._
import java.sql.DriverManager

/** Independent B: a row committed late with updated_at EQUAL to the watermark is missed by `>`; `>=` plus de-duplication catches it. */
object WatermarkEdge {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("watermark-edge")
    val wm = Framework.watermark(spark, "customers").get
    println(s"current watermark for customers: $wm")
    val c = DriverManager.getConnection(Secrets.jdbcUrl, Secrets.get("DB_USER"), Secrets.get("DB_PASSWORD"))
    c.createStatement().executeUpdate(s"MERGE INTO customers KEY (customer_id) VALUES ('C9999', 'Customer 9999', 'customer9999@example.com', 'Spain', TIMESTAMP '$wm')")
    c.close(); println(s"a late commit: C9999 with updated_at = $wm (the same second as the watermark)")
    def q(op: String) = spark.read.format("jdbc").option("url", Secrets.jdbcUrl).option("user", Secrets.get("DB_USER")).option("password", Secrets.get("DB_PASSWORD"))
      .option("query", s"SELECT customer_id, updated_at FROM customers WHERE updated_at $op TIMESTAMP '$wm'").load()
    val strict = q(">"); val inclusive = q(">=")
    println(s"updated_at >  watermark: ${strict.count()} rows (C9999 missed)")
    inclusive.createOrReplaceTempView("incl")
    val fresh = spark.sql("""SELECT i.* FROM incl i LEFT ANTI JOIN bronze.customers b
                            |  ON b.customer_id = i.CUSTOMER_ID AND b.updated_at = i.UPDATED_AT""".stripMargin)
    println(s"updated_at >= watermark: ${inclusive.count()} rows, of which ${fresh.count()} not already in bronze:")
    fresh.show(false)
    spark.stop()
  }
}
