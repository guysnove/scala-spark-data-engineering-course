package ingest

import org.apache.spark.sql.functions._

/** Compressed files: which ones Spark reads by itself, how many tasks it can use, and what to do with a .zip. */
object Compressed {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("compressed", delta = false)
    spark.conf.set("spark.sql.files.maxPartitionBytes", 64 * 1024)    // tiny splits, so splittability is visible on small files
    val dir = "data/landing/orders"
    for (f <- Seq("orders_2026-11-01.csv", "orders_2026-11-02.csv.gz", "orders_2026-11-03.csv.bz2", "orders_2026-11-04.zip")) {
      val df = spark.read.option("header", "true").csv(s"$dir/$f")
      val size = new java.io.File(s"$dir/$f").length()
      val first = df.columns.head.take(14).map(c => if (c >= ' ' && c <= '~') c else '?')        // a zip read as text is binary: show it safely
      println(f"$f%-28s ${size / 1024.0}%6.1f KB  partitions ${df.rdd.getNumPartitions}%2d  rows ${df.count()}%,6d  first column name: $first")
    }
    println("-- the .zip: read as bytes (binaryFile), then unpacked")
    val zipBytes = spark.read.format("binaryFile").load(s"$dir/orders_2026-11-04.zip").select("path", "length").first()
    println(s"   binaryFile row: ${zipBytes.getString(0).split("/").last}, ${zipBytes.getLong(1)} bytes")
    import spark.implicits._
    val lines = spark.read.format("binaryFile").load(s"$dir/orders_2026-11-04.zip").as[(String, java.sql.Timestamp, Long, Array[Byte])].flatMap { case (_, _, _, bytes) =>
      val zin = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(bytes))
      Iterator.continually(zin.getNextEntry).takeWhile(_ != null).flatMap(e => scala.io.Source.fromInputStream(zin, "UTF-8").getLines().toList.map(l => (e.getName, l))).toList
    }.toDF("entry", "line")
    lines.groupBy("entry").agg(count(lit(1)).as("lines")).orderBy("entry").show()
    spark.stop()
  }
}
