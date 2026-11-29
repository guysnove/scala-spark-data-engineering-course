package mon

import io.delta.tables.DeltaTable
import org.apache.spark.sql.{DataFrame, Dataset, SparkSession}
import org.apache.spark.sql.functions._
import org.apache.spark.sql.streaming._

/** Major Project 3: the transaction monitoring system. Five streaming queries, each with its own checkpoint:
  *   quality      - every message: invalid ones to a dead-letter topic; per-batch quality metrics (Delta, MERGE by batch)
  *   transactions - valid, de-duplicated, enriched with account data (stream-static join) -> Delta (exactly-once)
  *   rules        - per-account state (flatMapGroupsWithState): bursts and spikes -> alerts (idempotent MERGE) -> notifier
  *   blocked      - stream-stream join with card blocks: a blocked card used within 30 minutes -> alerts -> notifier
  *   spend        - 5-minute event-time windows of spend per country -> Delta (append)
  * Modes: available-now | run <seconds> | crash-rules <batchId> | fail-rules <batchId> (supervised restart) */
object Monitor {
  def kafka(spark: SparkSession, topic: String, max: Int = 3000): DataFrame =
    spark.readStream.format("kafka").option("kafka.bootstrap.servers", Common.bootstrap).option("subscribe", topic)
      .option("startingOffsets", "earliest").option("maxOffsetsPerTrigger", max).load()

  def parsed(spark: SparkSession): DataFrame =
    kafka(spark, Common.txTopic)
      .select(col("partition"), col("offset"), col("value").cast("string").as("raw"), from_json(col("value").cast("string"), Common.txSchema).as("t"))
      .select(col("partition"), col("offset"), col("raw"), col("t.*"))
      .withColumn("reason", when(col("txn_id").isNull || col("event_time").isNull || col("account_id").isNull, "malformed")
        .when(col("amount").isNull || col("amount") <= 0, "invalid amount"))

  /** Valid transactions, duplicates removed. dropDuplicatesWithinWatermark keeps each txn_id's first copy, and forgets
    * ids once the watermark has passed them, so its state stays bounded. */
  def valid(spark: SparkSession): DataFrame =
    parsed(spark).filter(col("reason").isNull).drop("reason", "raw")
      .withWatermark("event_time", "10 minutes")
      .dropDuplicatesWithinWatermark("txn_id")

  @volatile var injected = Set[String]()                       // faults already injected in this JVM
  def fault(kind: String, batch: Long, at: Option[(String, Long)]): Unit = at match {
    case Some((k, b)) if k == kind && b == batch =>
      val marker = new java.io.File(s"logs/fault-$kind-$b.done")
      if (!marker.exists) { marker.getParentFile.mkdirs(); marker.createNewFile()
        if (kind == "crash") { println(s"!! simulated crash in 'rules' batch $batch: alerts merged and notified, batch not committed (JVM halted)"); Runtime.getRuntime.halt(1) }
        else throw new RuntimeException(s"simulated transient failure in 'rules' batch $batch") }
    case _ =>
  }

  /** Retry a Delta write that lost a race with another writer (optimistic concurrency), with exponential backoff. */
  def retrying[A](what: String, attempts: Int = 5)(body: => A): A = {
    var n = 0
    while (true) {
      try return body
      catch { case e: io.delta.exceptions.DeltaConcurrentModificationException if n < attempts - 1 =>
        n += 1; val wait = 250L << n
        println(s"retry   $what: ${e.getClass.getSimpleName}, attempt ${n + 1} in $wait ms"); Thread.sleep(wait) }
    }
    throw new IllegalStateException("unreachable")
  }

  def alertSink(spark: SparkSession, name: String, faultAt: Option[(String, Long)])(df: Dataset[Alert], batch: Long): Unit = {
    val alerts = df.collect().toSeq.groupBy(_.alert_id).values.map(_.head).toSeq.sortBy(_.alert_id)
    // ^ alerts are few: fine to collect. One alert per id: a MERGE source must not contain the same key twice
    //   (a transaction can match two card blocks; both rows would be inserted)
    if (alerts.nonEmpty) {
      val path = s"${Common.lake}/alerts"
      retrying(s"$name batch $batch: MERGE into alerts") {                          // two queries merge into one table
        DeltaTable.forPath(spark, path).as("t").merge(spark.createDataFrame(alerts).as("s"), "t.alert_id = s.alert_id")
          .whenNotMatched().insertAll().execute()                                    // idempotent: an alert is inserted once
      }
      val st = Notifier.deliver(alerts)
      println(f"$name%-8s batch $batch%2d: ${alerts.size}%3d alerts merged; notifier: ${st.attempts} attempts, ${st.retries} retries, ${st.delivered} delivered, ${st.duplicates} duplicates ignored")
    }
    fault("crash", batch, faultAt.filter(_ => name == "rules")); fault("fail", batch, faultAt.filter(_ => name == "rules"))
  }

  def qualitySink(spark: SparkSession)(df: DataFrame, batch: Long): Unit = {
    df.persist()
    val bad = df.filter(col("reason").isNotNull)
    bad.select(col("reason").as("key"), to_json(struct(col("reason"), col("raw"), col("partition"), col("offset"))).as("value"))
      .write.format("kafka").option("kafka.bootstrap.servers", Common.bootstrap).option("topic", Common.dlqTopic).save()
    val m = df.agg(count("*").as("messages"), sum(when(col("reason").isNotNull, 1L).otherwise(0L)).as("invalid"))
      .withColumn("batch_id", lit(batch)).withColumn("invalid_pct", round(col("invalid") * 100.0 / col("messages"), 2).cast("double"))
      .withColumn("at", current_timestamp()).select("messages", "invalid", "batch_id", "invalid_pct", "at")
    val path = s"${Common.lake}/quality"
    DeltaTable.forPath(spark, path).as("t").merge(m.as("s"), "t.batch_id = s.batch_id").whenNotMatched().insertAll().execute()
    df.unpersist()
  }

  def start(spark: SparkSession, trigger: Trigger, faultAt: Option[(String, Long)]): Seq[StreamingQuery] = {
    import spark.implicits._
    val accounts = spark.read.format("delta").load(s"${Common.lake}/accounts")       // static: re-read at each micro-batch
    val v = valid(spark)
    val q1 = parsed(spark).writeStream.queryName("quality").foreachBatch(qualitySink(spark) _)
      .option("checkpointLocation", "checkpoints/quality").trigger(trigger).start()
    val q2 = v.join(accounts, Seq("account_id"), "left")                                // stream-static join
      .withColumn("abroad", col("country") =!= col("home_country"))
      .writeStream.queryName("transactions").format("delta").option("checkpointLocation", "checkpoints/transactions")
      .trigger(trigger).start(s"${Common.lake}/transactions")
    val q3 = v.select("txn_id", "account_id", "amount", "event_time").as[Tx]
      .groupByKey(_.account_id)
      .flatMapGroupsWithState(OutputMode.Append(), GroupStateTimeout.EventTimeTimeout())(Rules.apply _)
      .writeStream.queryName("rules").foreachBatch(alertSink(spark, "rules", faultAt) _)
      .option("checkpointLocation", "checkpoints/rules").trigger(trigger).start()
    val blocks = kafka(spark, Common.blockTopic).select(from_json(col("value").cast("string"), Common.blockSchema).as("b")).select("b.*")
      .withWatermark("blocked_at", "10 minutes")
    val q4 = v.as("t").join(blocks.as("b"), expr("""t.account_id = b.account_id AND
              t.event_time >= b.blocked_at AND t.event_time <= b.blocked_at + interval 30 minutes"""))   // stream-stream join
      .select(concat(lit("blocked-"), col("t.txn_id")).as("alert_id"), col("t.account_id"), lit("blocked_card").as("rule"),
        col("t.txn_id"), col("t.event_time"), concat(lit("card blocked at "), date_format(col("b.blocked_at"), "HH:mm:ss")).as("detail")).as[Alert]
      .writeStream.queryName("blocked").foreachBatch(alertSink(spark, "blocked", faultAt) _)
      .option("checkpointLocation", "checkpoints/blocked").trigger(trigger).start()
    val q5 = v.groupBy(window(col("event_time"), "5 minutes").as("w"), col("country"))
      .agg(count("*").as("transactions"), sum("amount").as("spend"))
      .select(col("w.start").as("window_start"), col("country"), col("transactions"), col("spend"))
      .writeStream.queryName("spend").format("delta").outputMode("append").option("checkpointLocation", "checkpoints/spend")
      .trigger(trigger).start(s"${Common.lake}/spend")
    Seq(q1, q2, q3, q4, q5)
  }

  def main(args: Array[String]): Unit = {
    val spark = Common.session("monitor-" + args.mkString("-"))
    val (trigger, seconds, faultAt) = args.head match {
      case "available-now" => (Trigger.AvailableNow(), 0, None)
      case "run" => (Trigger.ProcessingTime("5 seconds"), args(1).toInt, None)
      case "crash-rules" => (Trigger.AvailableNow(), 0, Some("crash" -> args(1).toLong))
      case "fail-rules" => (Trigger.AvailableNow(), 0, Some("fail" -> args(1).toLong))
    }
    spark.streams.addListener(new Metrics())
    // supervision: if a query fails, stop everything, wait (exponential backoff) and restart from the checkpoints
    var attempt = 0; var finished = false
    while (!finished) {
      val qs = start(spark, trigger, faultAt)
      try {
        if (seconds > 0) { Thread.sleep(seconds * 1000L); qs.foreach(_.stop()) } else qs.foreach(_.awaitTermination())
        finished = true
      } catch { case e: StreamingQueryException =>
        attempt += 1; qs.foreach(q => if (q.isActive) q.stop())
        val wait = 2L << attempt
        println(s"supervisor: a query failed (${e.getCause.getMessage.take(70)}); restart ${attempt} of 3 in $wait s")
        if (attempt >= 3) throw e
        Thread.sleep(wait * 1000); spark.streams.resetTerminated()
      }
    }
    spark.stop()
  }
}
