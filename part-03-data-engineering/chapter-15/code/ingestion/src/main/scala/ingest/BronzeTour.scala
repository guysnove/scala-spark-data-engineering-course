package ingest

import Common.sql

/** After the runs: what bronze and the ops tables let you answer. Lineage, nested data, versions, freshness, and schema history. */
object BronzeTour {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("bronze-tour")
    println("-- 1. Lineage: every order row knows its file and run")
    sql(spark, """SELECT _source_file, _run_id, count(*) AS rows, count(promo_code) AS with_promo_code
                 |FROM bronze.orders GROUP BY 1, 2 ORDER BY 1""".stripMargin)
    println("-- 2. Nested events, as landed: the most viewed products")
    sql(spark, """SELECT item AS product_id, count(*) AS views
                 |FROM bronze.events LATERAL VIEW explode(items) AS item
                 |WHERE type = 'view' GROUP BY 1 ORDER BY views DESC, product_id LIMIT 3""".stripMargin)
    println("-- 3. Bronze keeps every version it received; the latest per key is one QUALIFY away")
    sql(spark, """SELECT count(*) AS rows, count(DISTINCT product_id) AS products,
                 |       count(*) - count(DISTINCT product_id) AS extra_versions FROM bronze.products""".stripMargin)
    sql(spark, """SELECT product_id, price, updated_at, _run_id FROM bronze.products WHERE product_id IN ('P0025', 'P0026')
                 |ORDER BY product_id, updated_at""".stripMargin)
    sql(spark, """SELECT count(*) AS current_products, round(avg(price), 2) AS avg_current_price FROM (
                 |  SELECT * FROM bronze.products
                 |  QUALIFY row_number() OVER (PARTITION BY product_id ORDER BY updated_at DESC, _ingested_at DESC) = 1)""".stripMargin)
    println("-- 4. Monitoring: freshness and volume per source, from the audit table")
    sql(spark, """SELECT source,
                 |       max(finished_at) FILTER (WHERE status = 'SUCCEEDED') AS last_success,
                 |       max_by(rows_written, started_at) AS rows_last_run,
                 |       sum(rows_written) AS rows_total,
                 |       count_if(status = 'FAILED') AS failed_runs
                 |FROM ops.ingestion_audit GROUP BY source ORDER BY source""".stripMargin)
    println("-- 5. bronze.orders: the source's columns, the drifted one, and the framework's metadata columns")
    spark.sql("DESCRIBE bronze.orders").filter("col_name NOT LIKE '#%' AND col_name <> ''").select("col_name", "data_type").show(20, false)
    spark.stop()
  }
}
