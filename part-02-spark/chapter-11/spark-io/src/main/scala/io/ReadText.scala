package io

import org.apache.spark.sql.functions._

/** Text files: one row per line, in a single column called "value". Parse it yourself. */
object ReadText {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("read-text")
    val lines = spark.read.text("sources/events")
    lines.printSchema(); lines.show(3, truncate = false)
    val pattern = """^(\S+ \S+) (\w+)\s+(\w+) user=(\w+) ms=(\d+)$"""
    val events = lines.select(
      to_timestamp(regexp_extract(col("value"), pattern, 1)).as("ts"),
      regexp_extract(col("value"), pattern, 2).as("level"),
      regexp_extract(col("value"), pattern, 4).as("user"),
      regexp_extract(col("value"), pattern, 5).cast("int").as("ms"))
    events.show(3)
    events.groupBy("level").agg(count(lit(1)).as("events"), round(avg("ms"), 1).as("avg_ms")).orderBy("level").show()
    spark.stop()
  }
}
