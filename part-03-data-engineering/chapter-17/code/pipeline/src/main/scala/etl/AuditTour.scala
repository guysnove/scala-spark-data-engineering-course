package etl

import org.apache.spark.sql.functions._

/** What the audit columns and the table history tell you after backfills, late data and a reprocess. */
object AuditTour {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("audit-tour")
    println("-- bronze: every row knows its file, batch and run")
    spark.table("bronze.dispensing").filter("TXN_ID = 'T0100000'").select("TXN_ID", "STORE", "PRICE", "_batch_date", "_run_id", "_source").show(false)
    println("-- silver: a late row (dispensed 3 Nov, arrived 6 Nov), and a P007 row rewritten by the reprocess of 4 Nov")
    val cols = Seq("txn_id", "event_date", "product_id", "unit_price", "_batch_date", "_run_id")
    spark.table("silver.dispensing").filter("txn_id = 'T0690000'").select(cols.map(col): _*)
      .unionByName(spark.table("silver.dispensing").filter("product_id = 'P007' AND event_date = DATE'2026-11-04'").orderBy("txn_id").limit(1).select(cols.map(col): _*))
      .show(false)
    println("-- gold.daily_store_sales: every write replaced named partitions only (Delta history, newest first)")
    spark.sql("DESCRIBE HISTORY gold.daily_store_sales").select(col("version"), col("operation"),
      coalesce(col("operationParameters")("predicate"), lit("(created)")).as("replaced"), col("operationMetrics")("numOutputRows").as("rows_written"))
      .orderBy(desc("version")).show(10, false)
    spark.stop()
  }
}
