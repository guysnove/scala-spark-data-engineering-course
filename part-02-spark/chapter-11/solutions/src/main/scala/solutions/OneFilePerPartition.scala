package solutions

import org.apache.spark.sql.functions._

/** Independent C: partitionBy writes one file per (task x partition value). Repartition by the same columns first. */
object OneFilePerPartition {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("one-file-per-partition")
    val sales = spark.read.parquet(s"${Common.Data}/sales").withColumn("year", year(col("date"))).withColumn("month", month(col("date")))
      .repartition(6)                                                   // like data arriving in 6 pieces
    sales.write.mode("overwrite").partitionBy("year", "month").parquet("out/by-month-plain")
    sales.repartition(col("year"), col("month")).write.mode("overwrite").partitionBy("year", "month").parquet("out/by-month-repartitioned")
    for (p <- Seq("out/by-month-plain", "out/by-month-repartitioned"))
      println(f"$p%-28s ${Common.files(p).size}%4d files in ${new java.io.File(p).listFiles.filter(_.isDirectory).map(y => y.listFiles.count(_.isDirectory)).sum} month folders")
    spark.stop()
  }
}
