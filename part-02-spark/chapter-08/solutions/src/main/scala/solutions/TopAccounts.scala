package solutions

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

/** Independent B: the 5 accounts with the highest total spending, with Spark. Run Generate in spark-fundamentals first (data path as argument). */
object TopAccounts {
  def main(args: Array[String]): Unit = {
    val path  = args.headOption.getOrElse("../spark-fundamentals/data/transactions")
    val spark = SparkSession.builder().appName("top accounts").master("local[2]").getOrCreate()
    spark.sparkContext.setLogLevel("WARN")
    spark.read.option("header", "true").schema("id STRING, date DATE, account STRING, category STRING, amount DOUBLE").csv(path)
      .groupBy("account").agg(round(sum("amount"), 2).as("total"), count(lit(1)).as("transactions"))
      .orderBy(desc("total"), asc("account")).limit(5).show()
    spark.stop()
  }
}
