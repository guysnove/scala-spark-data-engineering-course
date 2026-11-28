package apis

import org.apache.spark.sql.functions._

/** Synthetic retail data: 3,000,000 sales lines in 6 CSV files, and 40 stores (as in Chapter 9). */
object Generate {
  def main(args: Array[String]): Unit = {
    val rows  = args.headOption.map(_.toLong).getOrElse(3000000L)
    val spark = Common.session("generate")
    spark.range(0, rows, 1, 6)
      .select(
        format_string("S%08d", col("id")).as("id"),
        date_add(lit("2026-01-01"), (col("id") * 13 % 334).cast("int")).as("date"),
        format_string("ST%02d", col("id") * 7 % 40 + 1).as("store"),
        format_string("P%03d", col("id") * 31 % 250 + 1).as("product"),
        (when(col("id") % 50 === 0, -1).otherwise(col("id") % 5 + 1)).as("quantity"),
        round((col("id") * 7907 % 9000) / 100.0 + 1, 2).as("price"))
      .write.mode("overwrite").option("header", "true").csv("data/sales")
    spark.read.option("header", "true").schema(Common.SalesSchema).csv("data/sales")
      .write.mode("overwrite").parquet("data/sales_parquet")              // the same data in a columnar format
    val regions = Seq("North", "South", "East", "West")
    spark.createDataFrame((1 to 40).map(i => Store(f"ST$i%02d", regions(i % 4), s"City ${i % 10 + 1}")))
      .coalesce(1).write.mode("overwrite").option("header", "true").csv("data/stores")
    println(f"wrote $rows%,d sales lines (CSV and Parquet) and 40 stores")
    spark.stop()
  }
}
