package opt

import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._

case class ClaimRow(claim_id: String, member_id: String, provider_id: String, service_date: java.sql.Date,
                    amount: java.math.BigDecimal, category: String, status: String, diagnosis_code: String, notes: String)

/** The chapter's project: a 2026 cost report (paid claims by region, plan and category, with a high-cost count).
  * `inefficient` is the version we were given; `optimized` is the same report after the fixes. Both write Parquet. */
object Pipeline {
  // --- the inefficient version ---------------------------------------------------------------------------------
  val paidIn2026 = udf((status: String, d: java.sql.Date) => status == "PAID" && d.toLocalDate.getYear == 2026)   // (2) opaque filter
  val highCost = udf((a: java.math.BigDecimal) => if (a.doubleValue > 1500) 1 else 0)                              // (3) a UDF for a CASE

  def inefficient(spark: SparkSession, out: String): Unit = {
    import spark.implicits._
    spark.conf.set("spark.sql.adaptive.enabled", "false")                       // (5) "AQE off, for predictable plans"
    spark.conf.set("spark.sql.autoBroadcastJoinThreshold", "-1")                //     and no broadcasts
    val claims = spark.read.parquet(Common.claims).as[ClaimRow].rdd             // (1) to an RDD of objects and back:
      .map(c => c.copy(category = c.category.toUpperCase)).toDF()               //     every column read and deserialised
    val members = spark.read.parquet(Common.members); val providers = spark.read.parquet(Common.providers)
    val joined = claims.join(members, "member_id").join(providers, "provider_id")
      .filter(paidIn2026(col("status"), col("service_date")))                   // (2) after the joins, and opaque to Catalyst
      .cache()                                                                  // (4) cached, used once
    joined.groupBy("region", "plan", "category")
      .agg(count("*").as("claims"), sum("amount").as("paid"), sum(highCost(col("amount"))).as("high_cost"))
      .orderBy("region", "plan", "category")                                    // (6) a global sort nobody needs
      .write.mode("overwrite").parquet(out)
    joined.unpersist()
    spark.conf.unset("spark.sql.adaptive.enabled"); spark.conf.unset("spark.sql.autoBroadcastJoinThreshold")
  }

  // --- the optimized version -----------------------------------------------------------------------------------
  def optimized(spark: SparkSession, out: String): Unit = {
    val claims = spark.read.parquet(Common.claims)
      .filter(col("status") === "PAID" && col("service_date") >= "2026-01-01" && col("service_date") < "2027-01-01")  // pushed into the scan
      .select(col("member_id"), col("provider_id"), col("amount"), upper(col("category")).as("category"))               // 6 of 9 columns read (4 kept, 2 filtered on)
    claims.join(spark.read.parquet(Common.members), "member_id")              // small dimensions: broadcast
      .join(spark.read.parquet(Common.providers), "provider_id")
      .groupBy("region", "plan", "category")
      .agg(count("*").as("claims"), sum("amount").as("paid"), sum(when(col("amount") > 1500, 1).otherwise(0)).as("high_cost"))
      .write.mode("overwrite").parquet(out)
  }

  def main(args: Array[String]): Unit = {
    val spark = Common.session("pipeline-benchmark")
    println("-- benchmark: 1 warm-up run, then 3 measured runs each")
    val slow = Bench.run(spark, "inefficient") { inefficient(spark, "data/out/inefficient") }
    val fast = Bench.run(spark, "optimized") { optimized(spark, "data/out/optimized") }
    println("-- the median run of each, measured")
    Metrics.header(); Metrics.line(slow); Metrics.line(fast)
    println(f"speed-up (median): ${slow.secs / fast.secs}%.1fx; rows read from files: ${slow.rowsRead}%,d -> ${fast.rowsRead}%,d")
    val a = spark.read.parquet("data/out/inefficient"); val b = spark.read.parquet("data/out/optimized")
    println(s"verify: ${a.count()} rows vs ${b.count()} rows; only in inefficient ${a.exceptAll(b).count()}, only in optimized ${b.exceptAll(a).count()}")
    b.orderBy("region", "plan", "category").show(6, truncate = false)
    spark.stop()
  }
}

/** Where the time goes in the inefficient version: its physical plan, operator by operator. */
object Diagnose {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("diagnose")
    spark.conf.set("spark.sql.adaptive.enabled", "false"); spark.conf.set("spark.sql.autoBroadcastJoinThreshold", "-1")
    import spark.implicits._
    val claims = spark.read.parquet(Common.claims).as[ClaimRow].rdd.map(c => c.copy(category = c.category.toUpperCase)).toDF()
    val q = claims.join(spark.read.parquet(Common.members), "member_id").join(spark.read.parquet(Common.providers), "provider_id")
      .filter(Pipeline.paidIn2026(col("status"), col("service_date")))
    println("-- inefficient: an RDD of objects as the source (every column), two sort-merge joins; the UDF filter is pushed down, but not into a scan")
    Common.grep(q.queryExecution.executedPlan.toString, "Scan", "ReadSchema", "SortMergeJoin", "Filter", "SerializeFromObject", "DeserializeToObject", "MapElements")
    spark.conf.unset("spark.sql.adaptive.enabled"); spark.conf.unset("spark.sql.autoBroadcastJoinThreshold")
    val o = spark.read.parquet(Common.claims).filter(col("status") === "PAID" && col("service_date") >= "2026-01-01" && col("service_date") < "2027-01-01")
      .select("member_id", "provider_id", "amount", "category").join(spark.read.parquet(Common.members), "member_id")
    println("-- optimized: filters pushed into the Parquet scan, 6 of 9 columns read, broadcast join")
    Common.grep(o.queryExecution.executedPlan.toString, "PushedFilters", "BroadcastHashJoin")
    spark.stop()
  }
}
