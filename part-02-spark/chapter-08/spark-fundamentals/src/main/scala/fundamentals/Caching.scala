package fundamentals

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

/** Distributed memory: cache a dataset in executor memory so later queries don't re-read and re-parse the files. */
object Caching {
  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder().appName("caching").master("local[2]").getOrCreate()
    spark.sparkContext.setLogLevel("WARN")
    val txs = spark.read.option("header", "true").schema("id STRING, date DATE, account STRING, category STRING, amount DOUBLE").csv("data/transactions")
      .select("category", "amount")

    def time(label: String)(q: => Long): Unit = { val t0 = System.nanoTime(); val r = q; println(f"  $label%-40s $r%,10d rows in ${(System.nanoTime() - t0) / 1e9}%.1f s") }

    println("without cache: every query reads the CSV files again")
    time("count travel")(txs.filter(col("category") === "TRAVEL").count())
    time("count rent")(txs.filter(col("category") === "RENT").count())

    txs.cache()                                                     // mark for caching (lazy)
    println("with cache:")
    time("count all (fills the cache)")(txs.count())
    time("count travel")(txs.filter(col("category") === "TRAVEL").count())
    time("count rent")(txs.filter(col("category") === "RENT").count())
    val used = spark.sparkContext.getRDDStorageInfo.map(_.memSize).sum
    println(f"cached in executor memory: ${used / 1e6}%.1f MB")
    txs.unpersist()
    spark.stop()
  }
}
