package solutions

import perf.{Common, Metrics}
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._

/** Independent A: windows on a skewed key. A window partitioned by provider sends all of P00001's million claims to one
  * task, and AQE's skew join can't help a window. We measure: each provider's latest claim three ways (a window, a salted
  * two-step window, an aggregate), and a running total, which needs every row. AQE is off so the 8 partitions stay visible. */
object SkewedWindow {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("skewed-window")
    spark.conf.set("spark.sql.adaptive.enabled", "false")
    val claims = spark.read.parquet(Common.claims)
    val newestFirst = Seq(col("service_date").desc, col("claim_id").desc)       // claim_id breaks ties: one answer only

    val window = claims.withColumn("rn", row_number().over(Window.partitionBy("provider_id").orderBy(newestFirst: _*)))
      .filter(col("rn") === 1).select("provider_id", "claim_id", "service_date")

    val salted = {
      val step1 = claims.withColumn("salt", pmod(hash(col("claim_id")), lit(16)))           // 16 sub-groups per provider
        .withColumn("rn", row_number().over(Window.partitionBy("provider_id", "salt").orderBy(newestFirst: _*)))
        .filter(col("rn") === 1)                                                             // the latest in each sub-group
      step1.withColumn("rn", row_number().over(Window.partitionBy("provider_id").orderBy(newestFirst: _*)))
        .filter(col("rn") === 1).select("provider_id", "claim_id", "service_date")          // at most 16 rows per provider now
    }

    val aggregate = claims.groupBy("provider_id")
      .agg(max(struct(col("service_date"), col("claim_id"))).as("m"))                       // structs compare field by field
      .select(col("provider_id"), col("m.claim_id"), col("m.service_date"))

    val running = claims.withColumn("running_paid", sum("amount").over(Window.partitionBy("provider_id")
        .orderBy("service_date", "claim_id").rowsBetween(Window.unboundedPreceding, Window.currentRow)))
      .agg(max("running_paid"))                                                              // every row is needed: no shortcut

    val stagesOf = scala.collection.mutable.LinkedHashMap[String, perf.Collector]()
    Metrics.header()
    val answers = for ((label, df) <- Seq("window by provider" -> window, "salted two-step window" -> salted, "aggregate: max(struct)" -> aggregate)) yield {
      val (rows, r, c) = Metrics.measure(spark, label) { df.orderBy("provider_id").collect().toSeq }
      Metrics.line(r); stagesOf += label -> c; rows
    }
    println(s"same answer from all three: ${answers.distinct.size == 1} (${answers.head.size} providers)")
    println(s"P00001's latest claim: ${answers.head.head}")
    val (_, rr, rc) = Metrics.measure(spark, "running total by provider") { running.collect() }
    Metrics.line(rr); stagesOf += "running total by provider" -> rc
    for ((label, c) <- stagesOf) { println(s"== $label"); Metrics.stages(c) }
    println("-- why the latest-claim window shuffled so little: the plan")
    window.queryExecution.executedPlan.toString.split("\n").filter(_.contains("WindowGroupLimit")).foreach(l => println(l.trim.take(110)))
    spark.stop()
  }
}
