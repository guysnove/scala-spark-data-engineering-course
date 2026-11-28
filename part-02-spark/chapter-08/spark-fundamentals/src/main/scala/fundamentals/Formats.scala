package fundamentals

import java.io.File
import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

/** Row-based text (CSV) vs. columnar, compressed binary (Parquet): the same data, stored two ways. */
object Formats {
  def size(dir: String): Long = new File(dir).listFiles().filter(_.getName.startsWith("part-")).map(_.length).sum

  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder().appName("formats").master("local[2]").getOrCreate()
    spark.sparkContext.setLogLevel("WARN")
    val schema = "id STRING, date DATE, account STRING, category STRING, amount DOUBLE"
    val csv = spark.read.option("header", "true").schema(schema).csv("data/transactions")
    csv.write.mode("overwrite").parquet("data/transactions-parquet")
    println(f"CSV     ${size("data/transactions") / 1e6}%8.1f MB")
    println(f"Parquet ${size("data/transactions-parquet") / 1e6}%8.1f MB")

    def time(label: String)(q: => Double): Unit = {
      val t0 = System.nanoTime(); val r = q
      println(f"  $label%-34s total ${r}%,.2f in ${(System.nanoTime() - t0) / 1e9}%.1f s")
    }
    for (round <- 1 to 2) {
      println(s"round $round: sum of one column")
      time("from CSV (reads every byte)")(spark.read.option("header", "true").schema(schema).csv("data/transactions").agg(sum("amount")).first().getDouble(0))
      time("from Parquet (reads one column)")(spark.read.parquet("data/transactions-parquet").agg(sum("amount")).first().getDouble(0))
    }
    spark.stop()
  }
}
