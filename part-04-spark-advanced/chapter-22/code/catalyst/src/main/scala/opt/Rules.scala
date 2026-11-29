package opt

import org.apache.spark.sql.functions._

/** Catalyst's optimizations, one at a time: what the rule changes in the plan, and what it saves at run time. */
object Rules {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("rules")
    spark.conf.set("spark.sql.adaptive.enabled", "false")
    val claims = spark.read.parquet(Common.claims); val sorted = spark.read.parquet(Common.sorted)

    println("-- 1. constant folding and boolean simplification")
    val folded = claims.filter(col("amount") > lit(10) * 100 && lit(true)).select("claim_id")
    Common.grep(folded.queryExecution.analyzed.toString, "Filter")
    Common.grep(folded.queryExecution.optimizedPlan.toString, "Filter")

    println("-- 2. predicate pushdown: a filter written after a join is moved below it, and into the Parquet scan")
    val providers = spark.read.parquet(Common.providers)
    val late = claims.join(providers, "provider_id").filter(col("service_date") === "2026-10-01" && col("region") === "North")
    Common.grep(late.queryExecution.analyzed.toString, "Filter", "Join")
    println("  after optimization:")
    Common.grep(late.queryExecution.executedPlan.toString, "PushedFilters", "BroadcastHashJoin", "SortMergeJoin")

    println("-- 3. column pruning: only the columns the query needs are read")
    Common.grep(claims.groupBy("category").agg(sum("amount")).queryExecution.executedPlan.toString, "ReadSchema")

    println("-- what pushdown saves: a one-day filter on the date-sorted copy (row groups carry min/max statistics)")
    val oneDay = () => sorted.filter(col("service_date") === "2026-10-01").agg(count("*"), sum("amount")).collect()
    val on = Bench.run(spark, "Parquet filter pushdown on") { oneDay() }
    spark.conf.set("spark.sql.parquet.filterPushdown", "false")
    val off = Bench.run(spark, "Parquet filter pushdown off") { oneDay() }
    spark.conf.unset("spark.sql.parquet.filterPushdown")
    println("-- what pruning saves: the same sum, reading 1 column vs touching all 9 (claims has a wide notes column)")
    val one = Bench.run(spark, "sum(amount): 1 column read") { claims.agg(sum("amount")).collect() }
    val all = Bench.run(spark, "the same, touching all 9 columns") {
      claims.agg(sum("amount"), max(length(concat_ws("|", claims.columns.map(col): _*)))).collect() }
    Metrics.header(); Seq(on, off, one, all).foreach(Metrics.line)
    println("-- the rules that fired: the optimizer's batches, as Spark reports them")
    val m = org.apache.spark.sql.catalyst.rules.RuleExecutor.dumpTimeSpent().split("\n")
    m.filter(l => Seq("PushDownPredicates", "ColumnPruning", "ConstantFolding", "BooleanSimplification", "CombineFilters").exists(l.contains))
      .foreach(l => println("  " + l.trim.replaceAll("\\s+", " ").take(120)))
    spark.stop()
  }
}
