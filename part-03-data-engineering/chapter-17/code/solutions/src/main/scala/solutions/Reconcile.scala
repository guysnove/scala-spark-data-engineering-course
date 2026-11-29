package solutions

import etl._

/** Independent C: reconcile every batch through the layers: bronze rows = silver rows + duplicates removed, and gold
  * revenue = silver revenue for every date. */
object Reconcile {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("reconcile")
    spark.sql("""SELECT b.batch, b.bronze_rows, b.distinct_txns, s.silver_rows_from_batch, b.bronze_rows - b.distinct_txns AS duplicates,
                |       b.distinct_txns = s.silver_rows_from_batch AS ok
                |FROM (SELECT _batch_date AS batch, count(*) AS bronze_rows, count(DISTINCT trim(TXN_ID)) AS distinct_txns FROM bronze.dispensing GROUP BY 1) b
                |JOIN (SELECT _batch_date AS batch, count(*) AS silver_rows_from_batch FROM silver.dispensing GROUP BY 1) s USING (batch)
                |ORDER BY 1""".stripMargin).show(false)
    spark.sql("""SELECT count(*) AS dates, count_if(g.revenue = s.revenue) AS dates_agreeing, sum(g.revenue) AS gold_total, sum(s.revenue) AS silver_total
                |FROM (SELECT event_date, sum(revenue) AS revenue FROM gold.daily_store_sales GROUP BY 1) g
                |JOIN (SELECT CAST(event_date AS STRING) AS event_date, sum(amount) AS revenue FROM silver.dispensing WHERE status = 'OK' GROUP BY 1) s
                |USING (event_date)""".stripMargin).show(false)
    spark.stop()
  }
}
