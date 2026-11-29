package io

import org.apache.spark.sql.functions._

/** The small-files problem: the same data in 2,000 tiny files or 4 normal ones. */
object SmallFiles {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("small-files")
    val sales = spark.read.parquet("data/sales")
    Common.time("write as 2,000 files (repartition(2000))")(sales.repartition(2000).write.mode("overwrite").parquet("out/small"))
    Common.time("write as 4 files (repartition(4))")(sales.repartition(4).write.mode("overwrite").parquet("out/normal"))
    for (p <- Seq("out/small", "out/normal")) {
      println(f"$p%-11s ${Common.count(p)}%5d files, ${Common.mb(Common.size(p))}, average ${Common.size(p) / Common.count(p) / 1024}%,d KB per file")
      spark.read.parquet(p).agg(sum("quantity")).collect()             // warm up
      Common.time(s"   read + sum(quantity)")(spark.read.parquet(p).agg(sum("quantity")).collect())
    }
    // Compaction: read the small files once, write them back as a few files
    Common.time("compact: read 2,000 files, write 4")(spark.read.parquet("out/small").coalesce(4).write.mode("overwrite").parquet("out/compacted"))
    println(s"compacted: ${Common.count("out/compacted")} files")
    // A cap on file size by rows, while writing
    sales.write.mode("overwrite").option("maxRecordsPerFile", 1000000).parquet("out/capped")
    println(s"maxRecordsPerFile = 1,000,000: ${Common.count("out/capped")} files")
    spark.stop()
  }
}
