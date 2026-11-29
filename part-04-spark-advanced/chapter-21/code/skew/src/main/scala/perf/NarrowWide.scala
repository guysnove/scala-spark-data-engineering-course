package perf

import org.apache.spark.sql.functions._

/** Narrow and wide transformations: which operations need a shuffle, what a shuffle writes and reads,
  * and how partial (map-side) aggregation shrinks what crosses the network. */
object NarrowWide {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("narrow-wide")
    spark.conf.set("spark.sql.adaptive.enabled", "false")       // see the plain plan first; AQE comes later in the chapter
    val claims = spark.read.parquet(Common.claims)

    val narrow = claims.filter(col("amount") > 1000).withColumn("year", year(col("service_date"))).select("claim_id", "provider_id", "amount", "year")
    val wide = claims.groupBy("provider_id").agg(count("*").as("claims"), sum("amount").as("paid"))
    val noCombine = claims.groupBy("provider_id").agg(collect_list("amount").as("amounts"))   // the "partial" result is the list itself
    val sorted = claims.orderBy(col("amount").desc)

    Metrics.header()
    for ((label, df) <- Seq("narrow: filter, withColumn, select" -> narrow, "wide: groupBy + sum" -> wide,
                            "wide: groupBy + collect_list" -> noCombine, "wide: orderBy" -> sorted)) {
      val (_, r, c) = Metrics.measure(spark, label) { df.write.format("noop").mode("overwrite").save() }
      Metrics.line(r)
    }
    println("-- what crossed the shuffle: partial aggregation on the map side")
    for ((label, df) <- Seq("groupBy + sum" -> wide, "groupBy + collect_list" -> noCombine)) {
      val (_, _, c) = Metrics.measure(spark, label) { df.write.format("noop").mode("overwrite").save() }
      val first = c.tasks.map(_.stage).min
      println(f"$label%-24s map side read ${c.tasks.filter(_.stage == first).map(_.records).sum}%,d rows -> shuffled ${c.tasks.filter(_.stage != first).map(_.records).sum}%,d rows, ${Common.mb(c.tasks.map(_.shuffleWrite).sum)}")
    }
    println("-- the physical plan of groupBy + sum")
    wide.explain()
    spark.stop()
  }
}
