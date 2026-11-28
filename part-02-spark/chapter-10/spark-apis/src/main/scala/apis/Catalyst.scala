package apis

import org.apache.spark.sql.functions._

/** The plans Catalyst produces for one query: what you wrote, what it optimised, and how it will run. */
object Catalyst {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("catalyst")
    val sales  = spark.read.option("header", "true").schema(Common.SalesSchema).csv("data/sales")
    val stores = spark.read.option("header", "true").schema(Common.StoresSchema).csv("data/stores")

    // Written "badly": join everything first, filter afterwards, compute a column we never use
    val q = sales.join(stores, "store")
      .withColumn("unused", upper(col("city")))
      .filter(col("region") === "North" && col("quantity") > 3)
      .groupBy("product").agg(sum(col("quantity") * col("price")).as("revenue"))

    val qe = q.queryExecution
    println("== 1. Parsed logical plan (what you wrote) ==");  println(qe.logical.numberedTreeString.trim)
    println("== 2. Optimized logical plan ==");                println(qe.optimizedPlan.numberedTreeString.trim)
    println("== 3. Physical plan ==");                         println(qe.executedPlan.numberedTreeString.trim)
    println(s"result rows: ${q.count()}")
    spark.stop()
  }
}
