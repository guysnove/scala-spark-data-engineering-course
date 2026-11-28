package retail

import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._

// Chapter 1: a small but complete data pipeline, from raw files to a business report.
// You don't need to understand this code yet: by Chapter 17 you'll build one like it yourself.
//   landing/ (raw CSV files) -> BRONZE (raw, kept as-is) -> SILVER (clean, valid, no duplicates) -> GOLD (business tables)
object RetailPipeline {
  def main(args: Array[String]): Unit = {
    val data = args.headOption.getOrElse("data")
    val spark = SparkSession.builder()
      .appName("Northwind retail pipeline")
      .master("local[*]")                                        // use every processor core on this machine
      .config("spark.sql.extensions", "io.delta.sql.DeltaSparkSessionExtension")
      .config("spark.sql.catalog.spark_catalog", "org.apache.spark.sql.delta.catalog.DeltaCatalog")
      .config("spark.sql.shuffle.partitions", "8")
      .getOrCreate()

    // 1. EXTRACT: read every daily file exactly as it arrived, as text, plus where and when it came from.
    val bronze = timed("1. bronze: raw files loaded") {
      val raw = spark.read.option("header", "true").csv(s"$data/landing/*.csv")
        .withColumn("source_file", element_at(split(input_file_name(), "/"), -1))
        .withColumn("ingested_at", current_timestamp())
      save(raw, s"$data/lake/bronze/sales")
    }

    // 2. TRANSFORM (clean): give each column its real type, check the rules, keep the bad rows aside.
    val (silver, rejected) = timed("2. silver: cleaned and checked") {
      val typed = bronze
        .withColumn("sold_at_raw", col("sold_at"))                   // SOLUTION C: keep the original text as evidence
        .withColumn("quantity_raw", col("quantity"))
        .withColumn("sold_at", try_to_timestamp(col("sold_at"), lit("yyyy-MM-dd'T'HH:mm:ss")))   // impossible times become null
        .withColumn("quantity", col("quantity").try_cast("int"))
        .withColumn("unit_price", col("unit_price").cast("decimal(10,2)"))
        .withColumn("problem",
          when(col("sold_at").isNull, "impossible date or time")
            .when(col("store_id").isNull, "missing store")
            .when(col("quantity") <= 0, "quantity must be positive"))
      val bad = typed.filter(col("problem").isNotNull)
      val good = typed.filter(col("problem").isNull).drop("problem", "sold_at_raw", "quantity_raw")   // silver doesn't need them
        .dropDuplicates("transaction_id")                          // a sale sent twice counts once
        .withColumn("amount", col("quantity") * col("unit_price"))
      (save(good, s"$data/lake/silver/sales"), save(bad, s"$data/lake/quarantine/sales"))
    }

    // 3. TRANSFORM (business): join with the stores and products, and add up.
    val stores = spark.read.option("header", "true").csv(s"$data/stores.csv")
    val products = spark.read.option("header", "true").csv(s"$data/products.csv")
    val daily = timed("3. gold: business tables built") {
      val enriched = silver.join(stores, "store_id").join(products.select("product_id", "category"), "product_id")
      save(enriched.groupBy(to_date(col("sold_at")).as("day"), col("region"))
                   .agg(round(sum("amount"), 2).as("revenue"), count("*").as("sales"))
                   .orderBy("day", "region"), s"$data/lake/gold/daily_revenue_by_region")
    }

    // 4. LOAD / SERVE: what the business sees.
    println()
    println(f"Rows arrived: ${bronze.count()}%,d   clean: ${silver.count()}%,d   set aside: ${rejected.count()}%,d")
    rejected.groupBy("problem").count().orderBy(desc("count")).show(truncate = false)
    println("Revenue by region, first day of the week:")
    daily.filter(col("day") === "2026-11-09").show(truncate = false)
    if (args.contains("--keep-ui")) { println("Spark UI: http://localhost:4040 (press Enter to stop)"); scala.io.StdIn.readLine() }
    spark.stop()
  }

  // Write a table in Delta Lake format, then read it back, so the next step starts from saved data.
  private def save(df: DataFrame, path: String): DataFrame = {
    df.write.format("delta").mode("overwrite").option("overwriteSchema", "true").save(path)
    df.sparkSession.read.format("delta").load(path)
  }

  private def timed[T](label: String)(work: => T): T = {
    val start = System.nanoTime(); val result = work
    println(f"$label%-36s ${(System.nanoTime() - start) / 1e9}%.1f s"); result
  }
}
