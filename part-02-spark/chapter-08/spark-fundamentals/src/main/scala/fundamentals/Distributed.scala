package fundamentals

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

/** The same totals with Spark. master decides how many executor threads run tasks in parallel. */
object Distributed {
  def main(args: Array[String]): Unit = {
    val master = args.headOption.getOrElse("local[2]")
    val hold   = args.lift(1).map(_.toInt).getOrElse(0)          // seconds to keep the Spark UI open
    val spark  = SparkSession.builder().appName(s"totals on $master").master(master).getOrCreate()
    spark.sparkContext.setLogLevel("WARN")

    val t0 = System.nanoTime()
    val txs = spark.read.option("header", "true").schema("id STRING, date DATE, account STRING, category STRING, amount DOUBLE")
      .csv("data/transactions")
    println(s"input partitions: ${txs.rdd.getNumPartitions}")

    val totals = txs.groupBy("category").agg(sum("amount").as("total"), count(lit(1)).as("n")).orderBy("category")
    totals.collect().foreach(r => println(f"  ${r.getString(0)}%-11s ${r.getDouble(1)}%,18.2f  ${r.getLong(2)}%,10d"))
    println(f"Spark ($master): ${(System.nanoTime() - t0) / 1e9}%.1f s with ${spark.sparkContext.defaultParallelism} parallel task slot(s)")

    if (hold > 0) { println(s"Spark UI at ${spark.sparkContext.uiWebUrl.getOrElse("-")} for $hold s"); Thread.sleep(hold * 1000L) }
    spark.stop()
  }
}
