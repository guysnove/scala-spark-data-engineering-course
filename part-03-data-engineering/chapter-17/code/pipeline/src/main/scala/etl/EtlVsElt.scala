package etl

import org.apache.spark.sql.functions._

/** The same transformation two ways. ETL: transform in the engine, load only the result. ELT: load the raw data first,
  * then transform inside the warehouse with SQL. On a lakehouse both run on Spark; what differs is where raw data lives
  * and who can re-derive results from it. */
object EtlVsElt {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("etl-vs-elt", delta = false)
    Seq("etl_demo", "elt_demo").foreach(db => spark.sql(s"DROP DATABASE IF EXISTS $db CASCADE"))
    Seq("etl_demo", "elt_demo").foreach(db => spark.sql(s"CREATE DATABASE $db"))
    val file = "data/landing/dispensing/dispensing_2026-11-01.csv"

    spark.read.option("header", "true").csv(file).count()           // warm up (the first Spark job pays start-up costs)
    // ETL: extract, transform (DataFrame API), load the curated result only
    Common.time("ETL: read, transform, load curated") {
      spark.read.option("header", "true").csv(file)
        .select(trim(col("TXN_ID")).as("txn_id"), upper(trim(col("STORE"))).as("store_id"),
          (expr("try_cast(QTY AS INT)") * expr("try_cast(PRICE AS DECIMAL(10,2))")).as("amount"), upper(trim(col("STATUS"))).as("status"))
        .dropDuplicates("txn_id").write.saveAsTable("etl_demo.sales")
    }
    // ELT: extract, load raw as it is, then transform with SQL where the data now lives
    Common.time("ELT: load raw") { spark.read.option("header", "true").csv(file).write.saveAsTable("elt_demo.raw_dispensing") }
    Common.time("ELT: transform in SQL") {
      spark.sql("""CREATE TABLE elt_demo.sales AS
                  |SELECT txn_id, store_id, amount, status FROM (
                  |  SELECT trim(TXN_ID) AS txn_id, upper(trim(STORE)) AS store_id, try_cast(QTY AS INT) * try_cast(PRICE AS DECIMAL(10,2)) AS amount,
                  |         upper(trim(STATUS)) AS status, row_number() OVER (PARTITION BY trim(TXN_ID) ORDER BY trim(TXN_ID)) AS rn
                  |  FROM elt_demo.raw_dispensing) WHERE rn = 1""".stripMargin)
    }
    spark.sql("""SELECT 'ETL' AS approach, count(*) AS rows, sum(amount) AS total FROM etl_demo.sales UNION ALL
                |SELECT 'ELT', count(*), sum(amount) FROM elt_demo.sales UNION ALL
                |SELECT 'ELT raw (kept)', count(*), NULL FROM elt_demo.raw_dispensing""".stripMargin).show(false)
    println("tables: " + spark.catalog.listTables("etl_demo").collect().map("etl_demo." + _.name).mkString(", ") + " | " +
      spark.catalog.listTables("elt_demo").collect().map("elt_demo." + _.name).mkString(", "))
    spark.stop()
  }
}
