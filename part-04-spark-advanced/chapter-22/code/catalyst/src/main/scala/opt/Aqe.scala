package opt

import org.apache.spark.sql.functions._

/** Adaptive Query Execution: re-planning between stages using the real sizes of shuffle outputs.
  * Here: a join whose right side looks big before running (45 MB of claims) but is tiny after its filter. */
object Aqe {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("aqe")
    val claims = spark.read.parquet(Common.claims)
    // the claims of the 100 most expensive members... found with a filter the planner can't size in advance
    val big = claims.filter(col("amount") > 2019).groupBy("member_id").agg(max("amount").as("top_amount"))
    val q = claims.join(big, "member_id").groupBy("category").agg(count("*").as("claims"), sum("amount").as("paid"))
    Metrics.header()
    val out = for (aqe <- Seq("false", "true")) yield {
      spark.conf.set("spark.sql.adaptive.enabled", aqe)
      val df = q.orderBy("category")
      val (rows, r) = Metrics.measure(spark, s"AQE $aqe") { df.collect().toSeq }
      Metrics.line(r)
      println(s"   plan (AQE $aqe):"); Common.grep(df.queryExecution.executedPlan.toString.split("== Initial Plan ==").head, "AdaptiveSparkPlan", "Join", "AQEShuffleRead", "Exchange")
      rows
    }
    println(s"same answer: ${out.distinct.size == 1}")
    out.head.foreach(println)
    spark.stop()
  }
}
