package io

import org.apache.spark.sql.functions._

/** The same 3,000,000 rows in five formats: size on disk, full read, and a one-column query. */
object Formats {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("formats")
    val sales = spark.read.parquet("data/sales")
    val formats = Seq("csv", "json", "parquet", "orc", "avro")
    for (f <- formats)
      Common.time(s"write $f")(sales.write.mode("overwrite").option("header", "true").format(f).save(s"out/formats/$f"))
    println()
    println(f"${"format"}%-8s ${"size"}%11s ${"files"}%6s ${"count all"}%10s ${"sum(quantity)"}%14s")
    for (f <- formats) {
      val df = if (f == "csv") spark.read.option("header", "true").schema(sales.schema).csv(s"out/formats/$f")
               else if (f == "json") spark.read.schema(sales.schema).json(s"out/formats/$f")
               else spark.read.format(f).load(s"out/formats/$f")
      def t(body: => Any) = { val t0 = System.nanoTime(); body; (System.nanoTime() - t0) / 1e9 }
      df.agg(sum("quantity")).collect()                                // warm up
      val all = t(df.cache().count()); df.unpersist()                  // cache() forces every column to be read and parsed
      val one = t(df.agg(sum("quantity")).collect())
      println(f"$f%-8s ${Common.mb(Common.size(s"out/formats/$f"))} ${Common.count(s"out/formats/$f")}%6d ${all}%9.2fs ${one}%13.2fs")
    }
    spark.stop()
  }
}
