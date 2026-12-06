package platform

import cloud.{Args, Schemas, Transform}
import org.apache.spark.scheduler.{SparkListener, SparkListenerTaskEnd}
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._

/** Chapter 30: performance experiments on the platform's own operations, measured, not guessed. Each experiment runs a
  * "before" and an "after" on the same data, twice, and reports the second (warm) run: wall time, the slowest task,
  * and the plan's key operator. Usage (local): Perf --files=data/landing/claims_2026-11-0[1-5].csv --out=perf.txt */
object Perf {
  final class Tasks extends SparkListener {                          // the slowest task: how skew shows up
    @volatile var max = 0L; @volatile var n = 0
    override def onTaskEnd(e: SparkListenerTaskEnd): Unit = synchronized { n += 1; max = math.max(max, e.taskInfo.duration) }
  }
  final case class M(experiment: String, variant: String, ms: Long, maxTaskMs: Long, tasks: Int, note: String)

  def time(spark: SparkSession, exp: String, variant: String, note: DataFrame => String)(f: => DataFrame): M = {
    def once() = { val t = new Tasks; spark.sparkContext.addSparkListener(t); val df = f; val t0 = System.nanoTime()
      df.write.format("noop").mode("overwrite").save(); val ms = (System.nanoTime() - t0) / 1000000
      Thread.sleep(300); spark.sparkContext.removeSparkListener(t); (df, ms, t.max, t.n) }
    once(); val (df, ms, mx, n) = once()
    M(exp, variant, ms, mx, n, note(df))
  }
  def op(df: DataFrame, names: String*): String = {                  // which of these operators the executed plan uses
    val p = df.queryExecution.executedPlan.toString; names.filter(p.contains).mkString(", ")
  }

  // the slow version, as it was first written: a Scala function per row, with a regex and a date parser built every call
  val slowAmount = udf { (s: String) => if (s == null) null else try new java.math.BigDecimal(s.trim.replaceAll("[,$]", "")) catch { case _: Exception => null } }
  val slowDate = udf { (s: String) => if (s == null) null else try java.sql.Date.valueOf(java.time.LocalDate.parse(s.trim, java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"))) catch { case _: Exception => null } }

  def main(argv: Array[String]): Unit = {
    val a = Args.parse(argv)
    val spark = SparkSession.builder().appName("perf").master(a.get("master").getOrElse("local[4]")).config("spark.ui.enabled", "false").getOrCreate()
    spark.sparkContext.setLogLevel("ERROR"); import spark.implicits._
    val raw = spark.read.option("header", "true").schema(Schemas.raw).csv(a("files").split(","): _*).withColumn("source_file", lit("f")).cache()
    val n = raw.count()
    val members = gov.MakeMembers.rows(20000).map(m => (m._1, m._8)).toDF("member_id", "plan")
      .withColumn("valid_from", lit("2026-01-01").cast("date")).withColumn("valid_to", lit("9999-12-31").cast("date"))
    val silver = Transform.toSilver(Transform.latest(Transform.validate(Transform.parse(raw), "2026-11-05").filter(size($"issues") === 0))).cache()
    silver.count()
    val out = scala.collection.mutable.ArrayBuffer[M]()

    // 1. the slow operation: parsing with Scala UDFs vs Spark's built-in expressions (the same rules)
    out += time(spark, "1 parse amounts + dates", "Scala UDFs (as first written)", _ => "UDFs: opaque to the optimizer")(
      raw.select(slowAmount($"amount").as("amount"), slowDate($"service_date").as("sd")).filter($"amount".isNotNull && $"sd".isNotNull))
    out += time(spark, "1 parse amounts + dates", "built-in expressions", _ => "try_cast / try_to_date, code-generated")(
      raw.select(expr(Transform.AmountRule).as("amount"), expr("try_to_date(trim(service_date), 'yyyy-MM-dd')").as("sd")).filter($"amount".isNotNull && $"sd".isNotNull))

    // 2. join: point-in-time plan lookup, sort-merge (no broadcast) vs broadcast of the small dimension
    spark.conf.set("spark.sql.autoBroadcastJoinThreshold", "-1"); spark.conf.set("spark.sql.adaptive.enabled", "false")
    spark.conf.set("spark.sql.shuffle.partitions", "8")                 // one change at a time: only the join strategy differs
    out += time(spark, "2 claims x member plans", "sort-merge join (broadcast off)", op(_, "SortMergeJoin", "BroadcastHashJoin"))(
      silver.join(members, silver("member_id") === members("member_id") && silver("service_date").between(members("valid_from"), members("valid_to"))).groupBy("plan").agg(sum("amount")))
    out += time(spark, "2 claims x member plans", "broadcast hash join", op(_, "SortMergeJoin", "BroadcastHashJoin"))(Gold.paidByPlanMonth(silver, members))

    // 3. partitions: 200 shuffle partitions (Spark's default) vs 8 for a 1-node job (broadcast back on, AQE still off)
    spark.conf.set("spark.sql.autoBroadcastJoinThreshold", "10MB"); spark.conf.set("spark.sql.shuffle.partitions", "200")
    out += time(spark, "3 gold member_month", "200 shuffle partitions", _ => "200 tiny tasks per shuffle")(Transform.gold(silver))
    spark.conf.set("spark.sql.shuffle.partitions", "8")
    out += time(spark, "3 gold member_month", "8 shuffle partitions", _ => "8 tasks: one per core, x2")(Transform.gold(silver))

    // 4. skew: one member with 40% of the claims, joined without broadcast; AQE off vs AQE skew-join on
    spark.conf.set("spark.sql.autoBroadcastJoinThreshold", "-1")
    val skewed = silver.withColumn("member_id", when(rand(7) < 0.4, lit("M00000")).otherwise($"member_id"))
    spark.conf.set("spark.sql.shuffle.partitions", "16")
    out += time(spark, "4 skewed join (40% one member)", "AQE off", op(_, "SortMergeJoin"))(skewed.join(members, "member_id").groupBy("plan").count())
    spark.conf.set("spark.sql.adaptive.enabled", "true"); spark.conf.set("spark.sql.adaptive.skewJoin.enabled", "true")
    spark.conf.set("spark.sql.adaptive.skewJoin.skewedPartitionThresholdInBytes", "1MB"); spark.conf.set("spark.sql.adaptive.advisoryPartitionSizeInBytes", "1MB")
    out += time(spark, "4 skewed join (40% one member)", "AQE skew join on", d => if (d.queryExecution.executedPlan.toString.contains("skew=true")) "plan: skew=true (partition split)" else "plan: no skew split")(skewed.join(members, "member_id").groupBy("plan").count())
    spark.conf.set("spark.sql.autoBroadcastJoinThreshold", "10MB"); spark.conf.set("spark.sql.shuffle.partitions", "8")

    // 5. caching: three questions about the same validated data, recomputed each time vs cached once
    val validated = Transform.validate(Transform.parse(raw.unpersist().select("*")), "2026-11-05")
    def three(df: DataFrame) = { val t0 = System.nanoTime(); df.filter(size($"issues") > 0).count(); df.groupBy("status").count().collect(); df.agg(sum("amount")).collect(); (System.nanoTime() - t0) / 1000000 }
    three(validated); out += M("5 three actions, one input", "no cache (re-reads the CSV each time)", three(validated), 0, 0, "")
    val c = validated.cache(); c.count(); out += M("5 three actions, one input", "cached once", three(c), 0, 0, "after one count() to fill the cache")

    val lines = Seq(f"rows: $n%,d (local[4], Spark ${spark.version})", "") ++ out.map(m => f"${m.experiment}%-32s ${m.variant}%-38s ${m.ms}%6d ms  slowest task ${m.maxTaskMs}%5d ms  ${m.tasks}%4d tasks  ${m.note}")
    lines.foreach(println)
    a.get("out").foreach(f => java.nio.file.Files.write(java.nio.file.Paths.get(f), lines.mkString("\n").getBytes))
    a.get("plans").foreach { f =>
      val plan = (df: DataFrame) => df.queryExecution.explainString(org.apache.spark.sql.execution.FormattedMode)
      java.nio.file.Files.write(java.nio.file.Paths.get(f), ("== before: Scala UDFs ==\n" + plan(raw.select(slowAmount($"amount"))) +
        "\n== after: built-in ==\n" + plan(raw.select(expr(Transform.AmountRule))) + "\n== gold.paid_by_plan_month ==\n" + plan(Gold.paidByPlanMonth(silver, members))).getBytes)
    }
  }
}
