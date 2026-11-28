package internals

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

/** Synthetic retail data: 3,000,000 sales lines in 6 files, and a small table of 40 stores. */
object Generate {
  def main(args: Array[String]): Unit = {
    val rows  = args.headOption.map(_.toLong).getOrElse(3000000L)
    val spark = SparkSession.builder().appName("generate").getOrCreate()

    spark.range(0, rows, 1, 6)
      .select(
        format_string("S%08d", col("id")).as("id"),
        date_add(lit("2026-01-01"), (col("id") * 13 % 334).cast("int")).as("date"),
        format_string("ST%02d", col("id") * 7 % 40 + 1).as("store"),
        format_string("P%03d", col("id") * 31 % 250 + 1).as("product"),
        (when(col("id") % 50 === 0, -1).otherwise(col("id") % 5 + 1)).as("quantity"),   // every 50th line is a return
        round((col("id") * 7907 % 9000) / 100.0 + 1, 2).as("price")
      )
      .write.mode("overwrite").option("header", "true").csv("data/sales")

    val regions = Seq("North", "South", "East", "West")
    val stores = (1 to 40).map(i => (f"ST$i%02d", regions(i % 4), s"City ${i % 10 + 1}"))
    spark.createDataFrame(stores).toDF("store", "region", "city")
      .coalesce(1).write.mode("overwrite").option("header", "true").csv("data/stores")

    println(f"wrote $rows%,d sales lines (6 files) and ${stores.size} stores")
    spark.stop()
  }
}
