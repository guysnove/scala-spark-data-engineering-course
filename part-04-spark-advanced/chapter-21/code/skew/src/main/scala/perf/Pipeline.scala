package perf

import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._

/** The chapter's project: a monthly provider report for 2026 (claims and paid per month, region and network).
  * SlowPipeline is the version we inherited. FastPipeline is the same report after the fixes. Compare checks they agree. */
object Pipeline {
  def summary(spark: SparkSession, label: String, out: String)(body: => Unit): Unit = {
    val (_, r, _) = Metrics.measure(spark, label)(body)
    val f = Common.files(out)
    Metrics.header(); Metrics.line(r)
    println(f"output: ${f.size}%,d files, ${Common.mb(f.map(_.length).sum)}")
  }
}

object SlowPipeline {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("slow-pipeline")
    spark.conf.set("spark.sql.adaptive.enabled", "false")            // "turned off during an incident last year"
    spark.conf.set("spark.sql.autoBroadcastJoinThreshold", "-1")     // "broadcast caused an out-of-memory once"
    val out = "data/out/slow"
    Pipeline.summary(spark, "slow pipeline", out) {
      val claims = spark.read.parquet(Common.claims)                  // (1) all 22 months, no layout to prune
        .repartition(200)                                             // (2) "more partitions = more parallel"
      val providers = spark.read.parquet(Common.providers)
      val joined = claims.join(providers, "provider_id")              // (3) sort-merge join on a skewed key
        .withColumn("service_month", date_format(col("service_date"), "yyyy-MM"))
        .filter(year(col("service_date")) === 2026)
      println(f"rows to report: ${joined.count()}%,d")                 // (4) an extra action: the whole join runs twice
      joined.groupBy("service_month", "region", "network")
        .agg(countDistinct("claim_id").as("claims"), sum("amount").as("paid"))   // (5) distinct count of a unique key
        .write.mode("overwrite").partitionBy("service_month").parquet(out)        // (6) each task writes a file into every month it holds
    }
    spark.stop()
  }
}

object FastPipeline {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("fast-pipeline")                       // AQE on (the default); broadcast threshold 10 MB (the default)
    val out = "data/out/fast"
    Pipeline.summary(spark, "fast pipeline", out) {
      val claims = spark.read.parquet(Common.claimsByMonth)           // (1) partitioned by month...
        .filter(col("service_month").startsWith("2026-"))             //     ...so only 2026's directories are read
      val providers = spark.read.parquet(Common.providers)
      val report = claims.join(broadcast(providers), "provider_id")   // (2,3) no repartition; a broadcast join: no shuffle of claims, no skew
        .groupBy("service_month", "region", "network")
        .agg(count("*").as("claims"), sum("amount").as("paid"))       // (5) claim_id is unique: count(*) is the same number
        .cache()                                                      // small result, used twice
      println(f"rows to report: ${report.agg(sum("claims")).first().getLong(0)}%,d")   // (4) counted from the small result
      report.repartition(col("service_month"))                        // (6) one file per month
        .write.mode("overwrite").partitionBy("service_month").parquet(out)
    }
    spark.stop()
  }
}

object Compare {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("compare")
    val slow = spark.read.parquet("data/out/slow"); val fast = spark.read.parquet("data/out/fast")
    println(f"slow: ${slow.count()} rows, fast: ${fast.count()} rows")
    println(s"rows only in slow: ${slow.exceptAll(fast).count()}, rows only in fast: ${fast.exceptAll(slow).count()}")
    fast.orderBy("service_month", "region", "network").show(6, truncate = false)
    spark.stop()
  }
}
