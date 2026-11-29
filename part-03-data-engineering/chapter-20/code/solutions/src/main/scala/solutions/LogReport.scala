package solutions

import org.apache.spark.sql.functions._

/** Independent B: observability. The framework's structured logs (one .jsonl file per run in logs/) are data: read them with Spark. */
object LogReport {
  def main(args: Array[String]): Unit = {
    val spark = fw.Common.session("log-report", delta = false)
    val logs = spark.read.json("logs")
    println(f"${logs.count()} log events from ${logs.select("run").distinct().count()} runs")
    logs.groupBy("dataset", "stage").count().orderBy("dataset", "stage").show(30, false)
    println("-- failures, as logged")
    logs.filter(col("stage") === "failed").select(col("run"), col("dataset"), substring(col("error"), 1, 80).as("error")).show(false)
    spark.stop()
  }
}
