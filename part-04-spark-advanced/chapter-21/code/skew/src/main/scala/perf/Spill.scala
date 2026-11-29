package perf

import org.apache.spark.sql.functions._

/** Disk spilling: when a task's data doesn't fit in its share of execution memory, Spark writes sorted runs to disk
  * and merges them later. We shrink the memory on purpose (spark.memory.fraction) to make it happen on a laptop. */
object Spill {
  def main(args: Array[String]): Unit = {
    val fraction = args.headOption.getOrElse("0.05")
    val spark = Common.session("spill", Map("spark.memory.fraction" -> fraction))   // fixed at start: a new JVM per setting
    spark.conf.set("spark.sql.adaptive.enabled", "false")
    val claims = spark.read.parquet(Common.claims)
    println(s"spark.memory.fraction = $fraction (execution + storage memory = fraction x (heap - 300 MB))")
    Metrics.header()
    for (n <- Seq(1, 8, 32)) {
      val (_, r, _) = Metrics.measure(spark, s"sort into $n partition(s)") {
        claims.repartition(n).sortWithinPartitions("member_id", "service_date").write.format("noop").mode("overwrite").save()
      }
      Metrics.line(r)
    }
    spark.stop()
  }
}
