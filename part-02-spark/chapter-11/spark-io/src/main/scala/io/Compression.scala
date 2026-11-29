package io

/** Compression codecs: size against speed. And why a gzipped CSV can't be split. */
object Compression {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("compression")
    val sales = spark.read.parquet("data/sales").coalesce(2)
    println(f"${"format + codec"}%-22s ${"size"}%11s ${"write"}%7s ${"read"}%7s")
    for ((fmt, codec) <- Seq("parquet" -> "none", "parquet" -> "snappy", "parquet" -> "gzip", "parquet" -> "zstd", "csv" -> "none", "csv" -> "gzip")) {
      val path = s"out/compression/$fmt-$codec"
      val t0 = System.nanoTime()
      sales.write.mode("overwrite").option("compression", codec).option("header", "true").format(fmt).save(path)
      val w = (System.nanoTime() - t0) / 1e9
      val t1 = System.nanoTime()
      spark.read.option("header", "true").format(fmt).load(path).foreach(_ => ())
      val r = (System.nanoTime() - t1) / 1e9
      println(f"${s"$fmt $codec"}%-22s ${Common.mb(Common.size(path))} ${w}%6.1fs ${r}%6.1fs")
    }
    // One big gzip file: Spark can't start reading in the middle of a gzip stream
    spark.read.parquet("data/sales").coalesce(1).write.mode("overwrite").option("compression", "gzip").option("header", "true").csv("out/compression/one-gz")
    spark.read.parquet("data/sales").coalesce(1).write.mode("overwrite").option("header", "true").csv("out/compression/one-plain")
    println(s"one gzip CSV file  -> ${spark.read.option("header", "true").csv("out/compression/one-gz").rdd.getNumPartitions} partition(s) when read")
    println(s"one plain CSV file -> ${spark.read.option("header", "true").csv("out/compression/one-plain").rdd.getNumPartitions} partition(s) when read")
    spark.stop()
  }
}
