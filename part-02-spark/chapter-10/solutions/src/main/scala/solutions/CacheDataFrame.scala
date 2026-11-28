package solutions

import org.apache.spark.sql.functions._

/** Guided 4: cache a DataFrame that two queries reuse. */
object CacheDataFrame {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("cache-df")
    def time[A](l: String)(b: => A): A = { val t = System.nanoTime(); val r = b; println(f"$l%-34s ${(System.nanoTime() - t) / 1e9}%5.2f s"); r }
    val sold = spark.read.option("header", "true").schema(Common.SalesSchema).csv(s"${Common.Data}/sales")
      .filter(col("quantity") > 0).withColumn("revenue", col("quantity") * col("price"))
    def queries(tag: String): Unit = {
      time(s"$tag: revenue by store")(sold.groupBy("store").agg(sum("revenue")).collect())
      time(s"$tag: lines by product")(sold.groupBy("product").count().collect())
    }
    queries("not cached")
    sold.cache(); time("cache(): first action fills it")(sold.count())
    queries("cached")
    println(s"storage level: ${sold.storageLevel.description}")
    spark.stop()
  }
}
