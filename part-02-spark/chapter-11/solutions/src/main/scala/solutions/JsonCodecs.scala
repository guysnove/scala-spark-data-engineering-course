package solutions

/** Independent B: one JSON file, three codecs. Size, and whether Spark can split it when reading. */
object JsonCodecs {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("json-codecs")
    val sales = spark.read.parquet(s"${Common.Data}/sales")
    println(f"${"codec"}%-8s ${"size"}%10s  partitions when read")
    for (codec <- Seq("none", "gzip", "bzip2")) {
      val p = s"out/json-$codec"
      sales.coalesce(1).write.mode("overwrite").option("compression", codec).json(p)
      val size = Common.files(p).map(_.length).sum / 1048576.0
      println(f"$codec%-8s ${size}%7.1f MB  ${spark.read.json(p).rdd.getNumPartitions}")
    }
    spark.stop()
  }
}
