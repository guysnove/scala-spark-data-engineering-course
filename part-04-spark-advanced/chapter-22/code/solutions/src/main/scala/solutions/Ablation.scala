package solutions

import opt.{Bench, ClaimRow, Common, Metrics, Pipeline}
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._

/** Independent A: which fix mattered? Start from the inefficient pipeline and remove one problem at a time,
  * cumulatively, benchmarking each step. Every step must still produce the same report. */
object Ablation {
  case class Opts(rdd: Boolean = true, udf: Boolean = true, plain: Boolean = true, cache: Boolean = true, sort: Boolean = true)

  def report(spark: SparkSession, o: Opts, out: String): Unit = {
    import spark.implicits._
    if (o.plain) { spark.conf.set("spark.sql.adaptive.enabled", "false"); spark.conf.set("spark.sql.autoBroadcastJoinThreshold", "-1") }
    else { spark.conf.unset("spark.sql.adaptive.enabled"); spark.conf.unset("spark.sql.autoBroadcastJoinThreshold") }
    val raw = spark.read.parquet(Common.claims)
    val claims = if (o.rdd) raw.as[ClaimRow].rdd.map(c => c.copy(category = c.category.toUpperCase)).toDF()
                 else raw.withColumn("category", upper(col("category")))
    val paid = if (o.udf) Pipeline.paidIn2026(col("status"), col("service_date"))
               else col("status") === "PAID" && col("service_date") >= "2026-01-01" && col("service_date") < "2027-01-01"
    var j: DataFrame = claims.filter(paid).join(spark.read.parquet(Common.members), "member_id").join(spark.read.parquet(Common.providers), "provider_id")
    if (o.cache) j = j.cache()
    val hc = if (o.udf) Pipeline.highCost(col("amount")) else when(col("amount") > 1500, 1).otherwise(0)
    var r = j.groupBy("region", "plan", "category").agg(count("*").as("claims"), sum("amount").as("paid"), sum(hc).as("high_cost"))
    if (o.sort) r = r.orderBy("region", "plan", "category")
    r.write.mode("overwrite").parquet(out)
    if (o.cache) j.unpersist()
  }

  def main(args: Array[String]): Unit = {
    val spark = Common.session("ablation")
    val steps = Seq("0 inefficient (all six problems)" -> Opts(),
      "1 + DataFrame instead of RDD round trip" -> Opts(rdd = false),
      "2 + built-in expressions instead of UDFs" -> Opts(rdd = false, udf = false),
      "3 + AQE and broadcast back on" -> Opts(rdd = false, udf = false, plain = false),
      "4 + no cache of a once-used result" -> Opts(rdd = false, udf = false, plain = false, cache = false),
      "5 + no global sort" -> Opts(rdd = false, udf = false, plain = false, cache = false, sort = false))
    val res = for ((label, o) <- steps) yield { val r = Bench.run(spark, label, warmups = 1, reps = 3) { report(spark, o, s"data/out/ablation_${label.take(1)}") }; r }
    Metrics.header(); res.foreach(Metrics.line)
    val first = spark.read.parquet("data/out/ablation_0")
    val same = steps.indices.forall(i => { val d = spark.read.parquet(s"data/out/ablation_$i"); d.exceptAll(first).isEmpty && first.exceptAll(d).isEmpty })
    println(s"all six outputs identical: $same")
    spark.stop()
  }
}
