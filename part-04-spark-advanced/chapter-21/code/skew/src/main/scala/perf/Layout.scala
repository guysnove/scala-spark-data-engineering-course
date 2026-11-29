package perf

import org.apache.spark.sql.execution.FileSourceScanExec
import org.apache.spark.sql.functions._

/** File layout: partitioned directories and partition pruning, and the small files problem. */
object Layout {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("layout")
    val claims = spark.read.parquet(Common.claims).withColumn("service_month", date_format(col("service_date"), "yyyy-MM"))

    println("-- 1. write partitioned by month: one directory per month, one file per month")
    claims.repartition(col("service_month")).write.mode("overwrite").partitionBy("service_month").parquet(Common.claimsByMonth)
    val good = Common.files(Common.claimsByMonth)
    println(f"${Common.claimsByMonth}: ${good.size} files, ${Common.mb(good.map(_.length).sum)}, about ${Common.mb(good.map(_.length).sum / good.size)} each")
    new java.io.File(Common.claimsByMonth).list().filter(_.startsWith("service_month")).sorted.take(3).foreach(d => println(s"  $d/"))

    println("-- 2. partition pruning: October 2026 only")
    val flat = spark.read.parquet(Common.claims).filter(date_format(col("service_date"), "yyyy-MM") === "2026-10")
    val byMonth = spark.read.parquet(Common.claimsByMonth).filter(col("service_month") === "2026-10")
    spark.conf.set("spark.sql.adaptive.enabled", "false")        // so the executed plan below is the final one
    for ((label, df) <- Seq("flat files, filter on a column" -> flat, "partitioned, filter on the partition" -> byMonth)) {
      val q = df.agg(sum("amount")); val t0 = System.nanoTime(); q.collect()
      val scan = q.queryExecution.executedPlan.collect { case s: FileSourceScanExec => s }.head   // the file scan, with its metrics
      println(f"$label%-38s files read: ${scan.metrics("numFiles").value}%3d  rows read: ${scan.metrics("numOutputRows").value}%,10d  ${(System.nanoTime() - t0) / 1e9}%5.1f s")
      println(s"   PartitionFilters: ${if (scan.partitionFilters.isEmpty) "(none)" else scan.partitionFilters.mkString(", ")}")
    }
    spark.conf.set("spark.sql.adaptive.enabled", "true")

    println("-- 3. the small files problem: 64 tasks each writing into every month")
    val small = "data/claims_small_files"
    claims.repartition(64).write.mode("overwrite").partitionBy("service_month").parquet(small)
    val sf = Common.files(small)
    println(f"$small: ${sf.size}%,d files, ${Common.mb(sf.map(_.length).sum)}, about ${sf.map(_.length).sum / sf.size / 1024}%,d KB each")
    Metrics.header()
    for ((label, path) <- Seq("read + aggregate, small files" -> small, "read + aggregate, 1 file per month" -> Common.claimsByMonth)) {
      val (_, r, _) = Metrics.measure(spark, label) {
        spark.read.parquet(path).groupBy("service_month").agg(sum("amount")).collect()
      }
      Metrics.line(r)
    }
    spark.stop()
  }
}
