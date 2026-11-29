package lake

import java.io.File
import org.apache.spark.sql.SparkSession

/** The practical project: a Delta Lake reporting pipeline, written in Spark SQL and run from Scala.
  *   sbt "runMain lake.ReportingPipeline init"          bronze / silver / gold databases; silver loaded from the history
  *   sbt "runMain lake.ReportingPipeline run 2026-11-01" one day: bronze append -> silver MERGE -> erasure -> gold rebuild -> checks
  *   sbt "runMain lake.ReportingPipeline report"         gold tables, silver history, time travel */
object ReportingPipeline {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("reporting-pipeline")
    args.toList match {
      case "init" :: Nil        => init(spark)
      case "run" :: day :: Nil  => run(spark, day)
      case "report" :: Nil      => report(spark)
      case _                    => println("usage: init | run yyyy-MM-dd | report")
    }
    spark.stop()
  }
  def sql(spark: SparkSession, q: String) = spark.sql(q)
  def metrics(spark: SparkSession, table: String) =
    spark.sql(s"DESCRIBE HISTORY $table LIMIT 1").first().getAs[scala.collection.Map[String, String]]("operationMetrics")

  def init(spark: SparkSession): Unit = {
    Seq("bronze", "silver", "gold").foreach(db => spark.sql(s"DROP DATABASE IF EXISTS $db CASCADE"))
    Seq("bronze", "silver", "gold").foreach(db => spark.sql(s"CREATE DATABASE $db"))
    spark.sql("""CREATE TABLE bronze.order_changes (
                |  order_id STRING, customer_id STRING, status STRING, amount DECIMAL(12,2), channel STRING, changed_at TIMESTAMP,
                |  ingest_date DATE, source_file STRING)
                |USING DELTA
                |COMMENT 'Raw order changes, exactly as received, one load per day'""".stripMargin)
    spark.sql("""CREATE TABLE silver.customers USING DELTA AS SELECT * FROM parquet.`data/history/customers`""")
    spark.sql("""CREATE TABLE silver.orders (
                |  order_id STRING NOT NULL, customer_id STRING, order_ts TIMESTAMP, status STRING, channel STRING,
                |  amount DECIMAL(12,2), updated_at TIMESTAMP)
                |USING DELTA
                |TBLPROPERTIES ('delta.enableDeletionVectors' = 'true')
                |COMMENT 'One row per order: its current state'""".stripMargin)
    spark.sql("ALTER TABLE silver.orders ADD CONSTRAINT known_status CHECK (status IN ('PLACED', 'SHIPPED', 'DELIVERED', 'CANCELLED', 'RETURNED'))")
    spark.sql("INSERT INTO silver.orders SELECT order_id, customer_id, order_ts, status, channel, amount, updated_at FROM parquet.`data/history/orders`")
    buildGold(spark)
    spark.sql("SHOW TABLES IN silver").show(); spark.sql("SHOW TABLES IN gold").show()
    println(f"silver.orders: ${spark.table("silver.orders").count()}%,d rows; silver.customers: ${spark.table("silver.customers").count()}%,d rows")
  }

  def run(spark: SparkSession, day: String): Unit = {
    spark.conf.set("spark.databricks.delta.commitInfo.userMetadata", s"bronze $day")
    // 1. BRONZE: land the raw file as-is. replaceWhere makes a re-run of the same day replace that day, not duplicate it.
    spark.read.json(s"data/changes/$day").select(org.apache.spark.sql.functions.col("*"), org.apache.spark.sql.functions.col("_metadata.file_name").as("source_file"))
      .createOrReplaceTempView("incoming")                     // _metadata: hidden column with the source file's details
    val base = Seq("order_id", "customer_id", "status", "amount", "channel", "changed_at", "source_file")
    val extra = spark.table("incoming").columns.toSeq.filterNot(base.contains)                // e.g. coupon_code, from day 3
    val newCols = extra.filterNot(spark.table("bronze.order_changes").columns.contains)
    if (newCols.nonEmpty) println(s"new column(s) in today's file: ${newCols.mkString(", ")} -> schema evolves")
    spark.sql(s"""SELECT order_id, customer_id, status, CAST(amount AS DECIMAL(12,2)) AS amount, channel, CAST(changed_at AS TIMESTAMP) AS changed_at,
                 |       DATE'$day' AS ingest_date, source_file ${extra.map(", " + _).mkString}
                 |FROM incoming""".stripMargin)            // the table's column order, plus any new columns at the end
      .write.format("delta").mode("overwrite").option("replaceWhere", s"ingest_date = DATE'$day'").option("mergeSchema", newCols.nonEmpty.toString)
      .saveAsTable("bronze.order_changes")
    val landed = metrics(spark, "bronze.order_changes")("numOutputRows").toLong
    println(f"1. bronze: $landed%,d raw rows landed for $day")

    // 2. SILVER: one change per order (latest wins), then MERGE. Older changes than what we hold are ignored.
    spark.sql(s"""CREATE OR REPLACE TEMP VIEW changes AS
                 |SELECT * FROM bronze.order_changes WHERE ingest_date = DATE'$day'
                 |QUALIFY row_number() OVER (PARTITION BY order_id ORDER BY changed_at DESC) = 1""".stripMargin)
    val distinctOrders = spark.table("changes").count()
    val hasCoupon = spark.table("changes").columns.contains("coupon_code")
    spark.conf.set("spark.databricks.delta.commitInfo.userMetadata", s"daily load $day")   // a label stored with each commit
    val merged = Common.time("2. silver MERGE")(spark.sql(
      s"""MERGE WITH SCHEMA EVOLUTION INTO silver.orders AS t
         |USING changes AS s
         |ON t.order_id = s.order_id
         |WHEN MATCHED AND s.changed_at > t.updated_at THEN
         |  UPDATE SET t.status = s.status, t.updated_at = s.changed_at
         |WHEN NOT MATCHED THEN
         |  INSERT (order_id, customer_id, order_ts, status, channel, amount, updated_at${if (hasCoupon) ", coupon_code" else ""})
         |  VALUES (s.order_id, s.customer_id, s.changed_at, s.status, s.channel, s.amount, s.changed_at${if (hasCoupon) ", s.coupon_code" else ""})""".stripMargin).first())
    // MERGE returns its own counts. (Reading the latest history entry would be wrong when nothing changed: no commit is made.)
    val (ins, upd) = (merged.getAs[Long]("num_inserted_rows"), merged.getAs[Long]("num_updated_rows"))
    println(f"   raw $landed%,d -> $distinctOrders%,d orders after keeping the latest change (${landed - distinctOrders}%,d duplicates or superseded)")
    println(f"   inserted $ins%,d, updated $upd%,d, ignored as older than what we hold ${distinctOrders - ins - upd}%,d")

    // 3. ERASURE requests: delete the customer record; break the link from their orders.
    val erasure = new File(s"data/changes/$day-erasure")
    if (erasure.exists) {
      spark.read.option("header", "true").csv(erasure.getPath).createOrReplaceTempView("erasure")
      // Delta's DELETE / UPDATE don't accept a subquery in the condition: MERGE ... WHEN MATCHED does the same job with a join.
      spark.conf.set("spark.databricks.delta.commitInfo.userMetadata", s"erasure $day")
      val del = spark.sql("MERGE INTO silver.customers t USING erasure s ON t.customer_id = s.customer_id WHEN MATCHED THEN DELETE")
        .first().getAs[Long]("num_deleted_rows")
      val upd2 = spark.sql("MERGE INTO silver.orders t USING erasure s ON t.customer_id = s.customer_id WHEN MATCHED THEN UPDATE SET t.customer_id = 'ERASED'")
        .first().getAs[Long]("num_updated_rows")
      println(s"3. erasure: $del customer record(s) deleted; $upd2 order(s) unlinked. Old versions still hold them until VACUUM.")
    }

    spark.conf.set("spark.databricks.delta.commitInfo.userMetadata", s"gold $day")
    // 4. GOLD: rebuild the reports from silver, in SQL.
    Common.time("4. gold rebuild")(buildGold(spark))

    // 5. CHECKS: the numbers must reconcile, or the run fails loudly.
    val c = spark.sql("""SELECT count(*) AS orders, count_if(amount IS NULL) AS no_amount, count(DISTINCT order_id) AS distinct_ids,
                        |       (SELECT sum(orders) FROM gold.daily_sales) AS gold_orders FROM silver.orders""".stripMargin).first()
    val ok = c.getLong(0) == c.getLong(2) && c.getLong(0) == c.getLong(3) && c.getLong(1) == 0
    println(f"5. checks: silver ${c.getLong(0)}%,d orders, ${c.getLong(2)}%,d distinct ids, gold total ${c.getLong(3)}%,d, missing amounts ${c.getLong(1)} -> ${if (ok) "OK" else "FAILED"}")
    if (!ok) sys.error("reconciliation failed")
  }

  def buildGold(spark: SparkSession): Unit = {
    spark.sql("""CREATE OR REPLACE TABLE gold.daily_sales USING DELTA AS
                |SELECT to_date(order_ts) AS order_date, channel,
                |       count(*) AS orders,
                |       count_if(status IN ('CANCELLED', 'RETURNED')) AS cancelled_or_returned,
                |       sum(amount) FILTER (WHERE status NOT IN ('CANCELLED', 'RETURNED')) AS net_revenue
                |FROM silver.orders GROUP BY 1, 2""".stripMargin)
    spark.sql("""CREATE OR REPLACE TABLE gold.country_month USING DELTA AS
                |WITH o AS (
                |  SELECT o.*, coalesce(c.country, 'UNKNOWN') AS country FROM silver.orders o
                |  LEFT JOIN silver.customers c ON c.customer_id = o.customer_id
                |  WHERE o.status NOT IN ('CANCELLED', 'RETURNED')
                |)
                |SELECT date_trunc('MONTH', order_ts) AS month, country, count(*) AS orders, sum(amount) AS revenue,
                |       rank() OVER (PARTITION BY date_trunc('MONTH', order_ts) ORDER BY sum(amount) DESC) AS rank_in_month
                |FROM o GROUP BY 1, 2""".stripMargin)
    spark.sql("""CREATE OR REPLACE TABLE gold.order_status USING DELTA AS
                |SELECT status, count(*) AS orders, sum(amount) AS amount, max(updated_at) AS last_change
                |FROM silver.orders GROUP BY status""".stripMargin)
  }

  def report(spark: SparkSession): Unit = {
    println("-- gold.order_status"); spark.sql("SELECT * FROM gold.order_status ORDER BY status").show(false)
    println("-- gold.daily_sales, last 4 days")
    spark.sql("SELECT * FROM gold.daily_sales WHERE order_date >= DATE'2026-10-31' ORDER BY order_date, channel").show(false)
    println("-- gold.country_month, November 2026")
    spark.sql("SELECT country, orders, revenue, rank_in_month FROM gold.country_month WHERE month = TIMESTAMP'2026-11-01' ORDER BY rank_in_month").show(false)
    println("-- silver.orders history")
    spark.sql("DESCRIBE HISTORY silver.orders").selectExpr("version", "operation", "userMetadata", "operationMetrics['numTargetRowsInserted'] AS inserted",
      "operationMetrics['numTargetRowsUpdated'] AS updated", "operationMetrics['numOutputRows'] AS written")
      .orderBy("version").show(false)
    println("-- time travel: status counts after each daily load")
    val merges = spark.sql("DESCRIBE HISTORY silver.orders").filter("userMetadata LIKE 'daily load%'").select("version").collect().map(_.getLong(0)).sorted
    val q = merges.map(v => s"SELECT $v AS version, status, count(*) AS n FROM silver.orders VERSION AS OF $v GROUP BY status").mkString(" UNION ALL ")
    spark.sql(s"SELECT * FROM ($q) PIVOT (sum(n) FOR status IN ('PLACED', 'SHIPPED', 'DELIVERED', 'CANCELLED', 'RETURNED')) ORDER BY version").show(false)
    println("-- coupons arrived on day 3 (schema evolution)")
    spark.sql("SELECT coupon_code, count(*) AS orders FROM silver.orders WHERE order_ts >= TIMESTAMP'2026-11-01' GROUP BY coupon_code").show()
  }
}
