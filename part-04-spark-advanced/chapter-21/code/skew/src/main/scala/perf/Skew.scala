package perf

import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._

/** Data skew in a join, and four ways to run it: a plain sort-merge join, salting, AQE's skew join, and a broadcast.
  * The question each time: paid and claims per region. All four must give the same answer. */
object Skew {
  def report(joined: DataFrame): DataFrame =
    joined.groupBy("region").agg(count("*").as("claims"), sum("amount").as("paid"))

  /** Salting: spread the hot key over N buckets. Each claim gets a random salt 0..N-1; each provider row is copied N times,
    * once per salt. The join key becomes (provider_id, salt), so P00001's rows land in N different partitions. */
  def salted(claims: DataFrame, providers: DataFrame, n: Int): DataFrame = {
    val c = claims.withColumn("salt", (rand(42) * n).cast("int"))
    val p = providers.withColumn("salt", explode(sequence(lit(0), lit(n - 1))))
    c.join(p, Seq("provider_id", "salt")).drop("salt")
  }

  def main(args: Array[String]): Unit = {
    val spark = Common.session("skew")
    val claims = spark.read.parquet(Common.claims); val providers = spark.read.parquet(Common.providers)
    def plain(): Unit = {
      spark.conf.set("spark.sql.adaptive.enabled", "false")                 // no runtime re-planning
      spark.conf.set("spark.sql.autoBroadcastJoinThreshold", "-1")          // pretend providers is too big to broadcast
    }
    plain()
    println("-- keys per shuffle partition: P00001 lands in one of the 8")
    claims.groupBy(pmod(hash(col("provider_id")), lit(8)).as("partition")).count().orderBy("partition").show()

    val runs = Seq[(String, () => DataFrame, () => Unit)](
      ("1 sort-merge join (skewed)", () => report(claims.join(providers, "provider_id")), () => plain()),
      ("2 salted join, 8 salts", () => report(salted(claims, providers, 8)), () => plain()),
      ("3 AQE skew join", () => report(claims.join(providers, "provider_id")), () => {
        spark.conf.set("spark.sql.adaptive.enabled", "true")
        spark.conf.set("spark.sql.adaptive.skewJoin.enabled", "true")
        spark.conf.set("spark.sql.adaptive.skewJoin.skewedPartitionFactor", "2")                 // default 5
        spark.conf.set("spark.sql.adaptive.skewJoin.skewedPartitionThresholdInBytes", "4MB")     // default 256MB: our data is small
        spark.conf.set("spark.sql.adaptive.advisoryPartitionSizeInBytes", "4MB")                 // the size AQE splits towards
      }),
      ("4 broadcast join", () => report(claims.join(broadcast(providers), "provider_id")), () => plain()))

    val results = for ((label, q, setup) <- runs) yield {
      setup(); val df = q()
      val (rows, r, c) = Metrics.measure(spark, label) { df.orderBy("region").collect() }
      println(s"== $label"); Metrics.stages(c)
      (r, rows.map(_.toString).mkString(";"))
    }
    println("-- summary (\"slowest task\" and \"records\" are for the heaviest stage)")
    Metrics.header(); results.foreach(x => Metrics.line(x._1))
    println(s"same answer from all four: ${results.map(_._2).distinct.size == 1}")
    results.head._2.split(";").foreach(println)

    println("-- the plans: 1 and 4")
    plain(); claims.join(providers, "provider_id").explain()
    claims.join(broadcast(providers), "provider_id").explain()
    spark.stop()
  }
}
