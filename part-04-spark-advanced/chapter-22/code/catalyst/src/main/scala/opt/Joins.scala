package opt

import org.apache.spark.sql.DataFrame
import org.apache.spark.sql.functions._

/** Join strategies: what Spark picks by itself, what each hint forces, and what each costs on the same join. */
object Joins {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("joins")
    spark.conf.set("spark.sql.adaptive.enabled", "false")                    // the static choice; AQE is next
    val claims = spark.read.parquet(Common.claims); val members = spark.read.parquet(Common.members)
    val q = (j: DataFrame) => j.groupBy("plan").agg(count("*").as("claims"), sum("amount").as("paid"))
    val runs = Seq(
      "default, no hint" -> (() => q(claims.join(members, "member_id"))),
      "hint: broadcast" -> (() => q(claims.join(members.hint("broadcast"), "member_id"))),
      "hint: merge (sort-merge)" -> (() => q(claims.join(members.hint("merge"), "member_id"))),
      "hint: shuffle_hash" -> (() => q(claims.join(members.hint("shuffle_hash"), "member_id"))),
      "threshold -1, no hint" -> (() => { spark.conf.set("spark.sql.autoBroadcastJoinThreshold", "-1"); q(claims.join(members, "member_id")) }))
    Metrics.header()
    val answers = for ((label, df) <- runs) yield {
      val d = df(); val strategy = d.queryExecution.executedPlan.toString.split("\n").map(_.trim).find(_.contains("Join")).get.split(" ").find(_.endsWith("Join")).get
      val (rows, r) = Metrics.measure(spark, label) { d.orderBy("plan").collect().toSeq }
      Metrics.line(r); println(s"   strategy: $strategy"); rows
    }
    println(s"same answer from all five: ${answers.distinct.size == 1}")
    spark.conf.unset("spark.sql.autoBroadcastJoinThreshold")
    println("-- a non-equi join: no key to hash or sort on")
    val bands = spark.createDataFrame(Seq((0, 500, "small"), (500, 1500, "medium"), (1500, 3000, "large"))).toDF("lo", "hi", "band")
    val ne = claims.join(bands, col("amount") >= col("lo") && col("amount") < col("hi"))
    Common.grep(ne.queryExecution.executedPlan.toString, "NestedLoopJoin")
    ne.groupBy("band").count().orderBy("band").show()
    spark.stop()
  }
}
