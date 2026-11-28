package fundamentals

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

/** Writes a large synthetic transactions dataset, in parallel: one file per partition (like blocks in HDFS). */
object Generate {
  def main(args: Array[String]): Unit = {
    val rows  = args.headOption.map(_.toLong).getOrElse(6000000L)
    val parts = args.lift(1).map(_.toInt).getOrElse(8)
    val spark = SparkSession.builder().appName("generate").master("local[2]").getOrCreate()
    val t0 = System.nanoTime()
    spark.range(0, rows, 1, parts)
      .select(
        format_string("T%09d", col("id")).as("id"),
        date_add(lit("2026-11-01"), (col("id") % 30).cast("int")).as("date"),
        format_string("NW-%04d", (col("id") * 7919 % 5000) + 1000).as("account"),
        element_at(array(lit("GROCERIES"), lit("TRAVEL"), lit("UTILITIES"), lit("EATING_OUT"), lit("RENT"), lit("CASH")), (col("id") * 31 % 6 + 1).cast("int")).as("category"),
        round((col("id") * 7907 % 50000) / 100.0 + 1, 2).as("amount")
      )
      .write.mode("overwrite").option("header", "true").csv("data/transactions")
    println(f"wrote $rows%,d rows in $parts partitions in ${(System.nanoTime() - t0) / 1e9}%.1f s")
    spark.stop()
  }
}
