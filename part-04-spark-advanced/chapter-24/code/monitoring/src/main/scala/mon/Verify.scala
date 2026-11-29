package mon

import org.apache.spark.sql.functions._

/** Reconciliation for the whole system: every message on the topic is accounted for, exactly once. */
object Verify {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("verify")
    def topic(t: String) = spark.read.format("kafka").option("kafka.bootstrap.servers", Common.bootstrap).option("subscribe", t).load()
    val msgs = topic(Common.txTopic).select(from_json(col("value").cast("string"), Common.txSchema).as("t")).select("t.*")
    val total = msgs.count()
    val malformed = msgs.filter(col("txn_id").isNull || col("event_time").isNull || col("account_id").isNull).count()
    val validMsgs = total - malformed; val uniqueIds = msgs.filter(col("event_time").isNotNull && col("account_id").isNotNull).select("txn_id").distinct().count()
    val tx = spark.read.format("delta").load(s"${Common.lake}/transactions")
    val (stored, storedUnique) = (tx.count(), tx.select("txn_id").distinct().count())
    val dlq = topic(Common.dlqTopic).count()
    println(f"messages on the topic        $total%,8d")
    println(f"  malformed -> dead letters  $malformed%,8d   (dead-letter topic holds $dlq%,d)")
    println(f"  valid messages             $validMsgs%,8d   unique txn_ids $uniqueIds%,d   duplicates ${validMsgs - uniqueIds}%,d")
    println(f"transactions table           $stored%,8d   unique $storedUnique%,d   ${if (stored == uniqueIds && stored == storedUnique) "RECONCILED: each transaction exactly once" else "MISMATCH"}")
    val alerts = spark.read.format("delta").load(s"${Common.lake}/alerts")
    println(f"alerts                       ${alerts.count()}%,8d   unique ids ${alerts.select("alert_id").distinct().count()}%,d")
    alerts.groupBy("rule").count().orderBy("rule").show()
    val received = scala.io.Source.fromFile("logs/notifier/received.jsonl").getLines().toSeq
    println(f"notifier received ${received.size}%,d alerts, ${received.distinct.size}%,d distinct")
    alerts.orderBy("event_time").select("rule", "account_id", "txn_id", "event_time", "detail").show(4, truncate = false)
    spark.stop()
  }
}

/** A health check over logs/metrics.jsonl: the latest batch of each query, judged against simple thresholds. */
object Health {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("health")
    val m = spark.read.json("logs/metrics.jsonl")
    val last = m.withColumn("rn", row_number().over(org.apache.spark.sql.expressions.Window.partitionBy("query").orderBy(desc("batch")))).filter(col("rn") === 1)
    val peak = m.groupBy("query").agg(max("state_rows").as("peak_state_rows"), max("duration_ms").as("max_ms"), sum("rows").as("total_rows"))
    last.join(peak, "query").select(col("query"), col("batch"), col("total_rows"), col("lag"), col("max_ms"), col("state_rows"), col("peak_state_rows"),
        when(col("lag") > 10000, "WARN: falling behind").when(col("max_ms") > 30000, "WARN: slow batches").otherwise("OK").as("status"))
      .orderBy("query").show(truncate = false)
    spark.stop()
  }
}
