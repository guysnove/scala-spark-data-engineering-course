package solutions

import perf.{Common, Metrics}
import org.apache.spark.sql.functions._

/** Independent B: how many shuffle partitions? The same aggregation (paid per member: 50,000 keys) with
  * spark.sql.shuffle.partitions = 2, 8, 64 and 400, AQE off; then 400 with AQE on, which coalesces small partitions. */
object ShufflePartitions {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("shuffle-partitions")
    val q = () => spark.read.parquet(Common.claims).groupBy("member_id").agg(count("*").as("claims"), sum("amount").as("paid"))
    Metrics.header()
    for ((n, aqe) <- Seq(("2", false), ("8", false), ("64", false), ("400", false), ("400", true))) {
      spark.conf.set("spark.sql.shuffle.partitions", n); spark.conf.set("spark.sql.adaptive.enabled", aqe.toString)
      val (_, r, c) = Metrics.measure(spark, s"shuffle.partitions=$n, AQE ${if (aqe) "on" else "off"}") {
        q().write.format("noop").mode("overwrite").save()
      }
      Metrics.line(r)
      val reduce = c.tasks.groupBy(_.stage).toSeq.maxBy(_._1)._2                      // the last stage: the reduce side
      println(f"   reduce side: ${reduce.size}%3d tasks, ${Common.mb(c.tasks.map(_.shuffleWrite).sum / math.max(1, reduce.size))} of shuffle data per task")
    }
    spark.stop()
  }
}
