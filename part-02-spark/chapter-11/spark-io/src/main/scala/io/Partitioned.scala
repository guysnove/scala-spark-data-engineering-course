package io

import org.apache.spark.sql.functions._
import org.apache.spark.sql.execution.FileSourceScanExec
import java.io.File

/** Partitioned output: one folder per value. Filters on partition columns skip whole folders (partition pruning). */
object Partitioned {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("partitioned")
    spark.conf.set("spark.sql.adaptive.enabled", "false")                // a plain physical plan, so we can read the scan's metrics
    val sales = spark.read.parquet("data/sales").withColumn("year", year(col("date"))).withColumn("month", month(col("date")))

    Common.time("write, not partitioned")(sales.write.mode("overwrite").parquet("out/flat"))
    Common.time("write, partitionBy(year, month)")(sales.repartition(col("year"), col("month")).write.mode("overwrite").partitionBy("year", "month").parquet("out/partitioned"))
    val years = new File("out/partitioned").listFiles.filter(_.isDirectory).map(_.getName).sorted
    println(s"folders: ${years.mkString(", ")}; inside year=2026: ${new File("out/partitioned/year=2026").listFiles.map(_.getName).sorted.take(4).mkString(", ")}, ...")
    println(s"files: flat ${Common.count("out/flat")}, partitioned ${Common.count("out/partitioned")}")

    val flat = spark.read.parquet("out/flat").filter(col("year") === 2026 && col("month") === 3)
    val part = spark.read.parquet("out/partitioned").filter(col("year") === 2026 && col("month") === 3)
    for ((name, df) <- Seq("flat" -> flat, "partitioned" -> part)) {
      df.agg(sum("quantity")).collect()                                 // warm up
      val q = df.agg(sum("quantity"))
      Common.time(s"$name: sum(quantity) for March 2026")(q.collect())
      val scan = q.queryExecution.executedPlan.collect { case s: FileSourceScanExec => s }.head
      println(f"   PartitionFilters: ${scan.partitionFilters.map(_.sql).mkString("[", ", ", "]")}")
      println(f"   files read: ${scan.metrics("numFiles").value}%,d   bytes read: ${scan.metrics("filesSize").value / 1048576.0}%.1f MB   rows output by scan: ${scan.metrics("numOutputRows").value}%,d")
    }
    spark.stop()
  }
}
