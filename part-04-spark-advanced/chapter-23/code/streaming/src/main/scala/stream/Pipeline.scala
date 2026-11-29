package stream

import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._
import org.apache.spark.sql.streaming.{StreamingQuery, StreamingQueryListener, Trigger}

/** The chapter's project: read transaction events from Kafka, validate them, and write
  *   data/valid        - valid transactions (Parquet, partitioned by event date)
  *   data/quarantine   - invalid events, with the reason and where they came from (topic, partition, offset)
  *   data/by_category  - spend per category per 5-minute event-time window (Parquet, append mode, watermark 10 minutes)
  * Each sink is a streaming query with its own checkpoint. Modes:
  *   available-now     - process everything available, then stop (a scheduled "streaming batch")
  *   run <seconds>     - run continuously with a 5-second trigger for that long, then stop
  *   crash <batches>   - run continuously and kill the JVM after that many micro-batches, to test recovery */
object Pipeline {
  val currencies = Seq("EUR", "USD", "GBP")

  def validated(spark: SparkSession): DataFrame = {
    val raw = spark.readStream.format("kafka")
      .option("kafka.bootstrap.servers", Common.bootstrap).option("subscribe", Common.topic)
      .option("startingOffsets", "earliest").option("maxOffsetsPerTrigger", 2000).load()
    raw.select(col("topic"), col("partition"), col("offset"), col("timestamp").as("kafka_time"),
        col("value").cast("string").as("raw"), from_json(col("value").cast("string"), Common.schema).as("t"))
      .select(col("*"), col("t.*")).drop("t")
      .withColumn("reason",
        when(col("txn_id").isNull || col("event_time").isNull, lit("malformed"))     // from_json gives nulls for bad JSON
        .when(col("account_id").isNull, lit("missing account"))
        .when(col("amount").isNull || col("amount") <= 0, lit("invalid amount"))
        .when(!col("currency").isin(currencies: _*), lit("unknown currency")))
  }

  def start(spark: SparkSession, trigger: Trigger): Seq[StreamingQuery] = {
    val v = validated(spark)
    val valid = v.filter(col("reason").isNull)
      .select("txn_id", "account_id", "merchant", "category", "amount", "currency", "country", "event_time", "kafka_time")
      .withColumn("event_date", to_date(col("event_time")))
    val bad = v.filter(col("reason").isNotNull).select("reason", "raw", "topic", "partition", "offset", "kafka_time")
    val byCategory = valid.withWatermark("event_time", "10 minutes")
      .groupBy(window(col("event_time"), "5 minutes").as("w"), col("category"))
      .agg(count("*").as("transactions"), sum("amount").as("spend"))
      .select(col("w.start").as("window_start"), col("w.end").as("window_end"), col("category"), col("transactions"), col("spend"))
    Seq(
      valid.writeStream.queryName("valid").format("parquet").partitionBy("event_date")
        .option("path", "data/valid").option("checkpointLocation", "checkpoints/valid").trigger(trigger).start(),
      bad.writeStream.queryName("quarantine").format("parquet")
        .option("path", "data/quarantine").option("checkpointLocation", "checkpoints/quarantine").trigger(trigger).start(),
      byCategory.writeStream.queryName("by_category").format("parquet").outputMode("append")
        .option("path", "data/by_category").option("checkpointLocation", "checkpoints/by_category").trigger(trigger).start())
  }

  /** Monitoring: Spark calls this listener after every micro-batch of every query. */
  class Monitor(crashAfter: Int) extends StreamingQueryListener {
    @volatile var batches = 0
    def onQueryStarted(e: StreamingQueryListener.QueryStartedEvent): Unit = println(s"started  ${e.name} (run ${e.runId.toString.take(8)})")
    def onQueryProgress(e: StreamingQueryListener.QueryProgressEvent): Unit = {
      val p = e.progress
      if (p.numInputRows > 0 || p.name == "by_category") {
        val wm = Option(p.eventTime.get("watermark")).map(_.replace("T", " ").take(19)).getOrElse("-")
        val state = p.stateOperators.headOption.map(s => f" state rows ${s.numRowsTotal}%,d").getOrElse("")
        println(f"progress ${p.name}%-11s batch ${p.batchId}%2d: ${p.numInputRows}%,6d rows, ${p.batchDuration}%,6d ms, watermark $wm$state")
      }
      if (p.name == "valid" && p.numInputRows > 0) { batches += 1; if (crashAfter > 0 && batches >= crashAfter) {
        println(s"!! simulated crash after $batches micro-batches of 'valid' (JVM halted, no clean shutdown)"); Runtime.getRuntime.halt(1) } }
    }
    def onQueryTerminated(e: StreamingQueryListener.QueryTerminatedEvent): Unit = println(s"stopped  ${e.id.toString.take(8)}${e.exception.map(x => " with error: " + x.take(80)).getOrElse("")}")
  }

  def main(args: Array[String]): Unit = {
    val spark = Common.session("pipeline-" + args.head)
    val (trigger, seconds, crash) = args.head match {
      case "available-now" => (Trigger.AvailableNow(), 0, 0)
      case "run" => (Trigger.ProcessingTime("5 seconds"), args(1).toInt, 0)
      case "crash" => (Trigger.ProcessingTime("5 seconds"), 600, args(1).toInt)
    }
    spark.streams.addListener(new Monitor(crash))
    val qs = start(spark, trigger)
    if (seconds == 0) qs.foreach(_.awaitTermination())
    else { Thread.sleep(seconds * 1000L); qs.foreach(_.stop()) }
    spark.stop()
  }
}

/** Reconciliation: every event on the topic is either valid or quarantined, exactly once. */
object Verify {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("verify")
    val onTopic = spark.read.format("kafka").option("kafka.bootstrap.servers", Common.bootstrap).option("subscribe", Common.topic).load().count()
    val valid = spark.read.parquet("data/valid"); val bad = spark.read.parquet("data/quarantine")
    val (v, b) = (valid.count(), bad.count())
    println(f"on the topic: $onTopic%,d   valid: $v%,d   quarantined: $b%,d   valid + quarantined = ${v + b}%,d   ${if (v + b == onTopic) "RECONCILED" else "MISMATCH"}")
    println(f"duplicate txn_ids in valid: ${v - valid.select("txn_id").distinct().count()}")
    bad.groupBy("reason").count().orderBy(desc("count")).show(truncate = false)
    val agg = spark.read.parquet("data/by_category")
    println(f"by_category: ${agg.count()} closed windows, ${agg.agg(sum("transactions")).first().getLong(0)}%,d transactions in them " +
      f"(of $v%,d valid; windows still open stay in state until the watermark passes)")
    agg.orderBy("window_start", "category").show(6, truncate = false)
    spark.stop()
  }
}
