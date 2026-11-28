package internals

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

/** The practical project: a monthly revenue report per region, analysed in the Spark UI. */
object Pipeline {
  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder().appName("revenue-report").getOrCreate()
    val sc = spark.sparkContext
    val trace = new Trace; val report = new StageReport
    sc.addSparkListener(trace); sc.addSparkListener(report)

    val sales = spark.read.option("header", "true")
      .schema("id STRING, date DATE, store STRING, product STRING, quantity INT, price DOUBLE").csv("data/sales")
    val stores = spark.read.option("header", "true").schema("store STRING, region STRING, city STRING").csv("data/stores")

    val monthly = sales
      .filter(col("quantity") > 0)                                               // narrow
      .withColumn("revenue", col("quantity") * col("price"))                     // narrow
      .withColumn("month", date_format(col("date"), "yyyy-MM"))                  // narrow
      .join(stores, "store")                                                     // join: wide, unless the small side is broadcast
      .groupBy("region", "month")                                                // wide: shuffle by (region, month)
      .agg(round(sum("revenue"), 2).as("revenue"), count(lit(1)).as("lines"))
      .orderBy("region", "month")                                                // wide: a range shuffle to sort

    sc.setJobDescription("write the report")
    monthly.write.mode("overwrite").parquet("out/monthly")

    sc.setJobDescription("show the first rows")
    spark.read.parquet("out/monthly").show(6)

    Thread.sleep(500)
    println("Stage metrics:"); report.print()
    spark.stop()
  }
}
