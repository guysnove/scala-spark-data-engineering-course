package mon

import java.util.Properties
import org.apache.kafka.clients.producer.{KafkaProducer, ProducerConfig, ProducerRecord, RecordMetadata}
import org.apache.kafka.common.serialization.StringSerializer
import org.apache.spark.sql.functions._
import scala.util.Random

/** Synthetic events (no real people) with the problems a monitoring system must survive:
  *   - duplicates: 2% of transactions are sent twice, a few seconds later (an upstream retry), same txn_id
  *   - poison messages: 0.5% are not valid JSON
  *   - late events: 3% arrive 2-8 minutes after their event time
  *   - patterns to detect: bursts (8 transactions in under a second), amount spikes, use of a blocked card
  * Card blocks go to a second topic.  runMain mon.Gen <count> <seed> <start ISO> [eventsPerSecond] */
object Gen {
  def producer(): KafkaProducer[String, String] = {
    val p = new Properties()
    p.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, Common.bootstrap)
    p.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, classOf[StringSerializer].getName)
    p.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, classOf[StringSerializer].getName)
    p.put(ProducerConfig.ACKS_CONFIG, "all"); p.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, "true"); p.put(ProducerConfig.LINGER_MS_CONFIG, "5")
    new KafkaProducer[String, String](p)
  }
  def main(args: Array[String]): Unit = {
    val count = args(0).toInt; val seed = args(1).toLong; val rnd = new Random(seed); val start = java.time.Instant.parse(args(2))
    val perSecond = if (args.length > 3) args(3).toInt else 0
    val prod = producer(); val pending = scala.collection.mutable.Queue[(Int, String, String)]()
    var sent = 0; var dups = 0; var poison = 0; var blocks = 0
    def send(topic: String, key: String, value: String): Unit = { prod.send(new ProducerRecord(topic, key, value)); if (topic == Common.txTopic) sent += 1 }
    val t0 = System.nanoTime()
    for (i <- 1 to count) {
      val burst = (i / 400) % 5 == 0 && i % 400 < 8                                  // every 2,000 events: an 8-transaction burst
      val account = if (burst) f"A${(seed * 7 + i / 400) % 200 + 1}%04d" else f"A${rnd.nextInt(200) + 1}%04d"
      val lateBy = if (rnd.nextInt(100) < 3) 120 + rnd.nextInt(360) else 0
      val time = start.plusMillis(i * 100L - lateBy * 1000L)
      val spike = rnd.nextInt(1000) == 0
      val amount = if (spike) f"${5000 + rnd.nextInt(5000)}%.2f" else f"${5 + rnd.nextInt(20000) / 100.0}%.2f"
      val id = f"T$seed-$i%06d"
      val value = if (rnd.nextInt(200) == 0) { poison += 1; s"""{"txn_id":"$id","account_id":"$account","amount":""" }
                  else s"""{"txn_id":"$id","account_id":"$account","merchant":"M${rnd.nextInt(80)}","amount":$amount,"currency":"EUR","country":"${Seq("NL", "DE", "FR", "BE")(rnd.nextInt(4))}","event_time":"$time"}"""
      send(Common.txTopic, account, value)
      if (rnd.nextInt(100) < 2) { pending.enqueue((i + 20 + rnd.nextInt(30), account, value)); dups += 1 }  // resent later
      while (pending.nonEmpty && pending.head._1 <= i) { val (_, k, v) = pending.dequeue(); send(Common.txTopic, k, v) }
      if (i % 1000 == 500) {                                                           // a card is blocked; its account keeps transacting
        val acct = f"A${200 + (seed - 1) * 6 + i / 1000 + 1}%04d"; blocks += 1          // accounts A0201+ only appear here
        send(Common.blockTopic, acct, s"""{"account_id":"$acct","reason":"reported stolen","blocked_at":"${start.plusMillis(i * 100L)}"}""")
        for (j <- 1 to 3) send(Common.txTopic, acct, s"""{"txn_id":"$id-B$j","account_id":"$acct","merchant":"M99","amount":${100 + j}.00,"currency":"EUR","country":"FR","event_time":"${start.plusMillis(i * 100L + j * 60000L)}"}""")
      }
      if (perSecond > 0) { val due = i * 1e9 / perSecond; val now = System.nanoTime() - t0; if (now < due) Thread.sleep(((due - now) / 1e6).toLong) }
    }
    pending.foreach { case (_, k, v) => send(Common.txTopic, k, v) }
    prod.flush(); prod.close()
    println(f"sent $sent%,d transaction messages ($count%,d events + ${blocks * 3} after blocks + $dups%,d duplicates; $poison%,d malformed) and $blocks card blocks in ${(System.nanoTime() - t0) / 1e9}%.1f s")
  }
}

/** Reference data: one row per account (a slowly changing table, joined to the stream as a static DataFrame). */
object MakeAccounts {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("make-accounts")
    spark.range(1, 231).select(format_string("A%04d", col("id")).as("account_id"),
        element_at(array(lit("NL"), lit("DE"), lit("FR"), lit("BE")), (pmod(col("id"), lit(4)) + 1).cast("int")).as("home_country"),
        element_at(array(lit("low"), lit("low"), lit("medium"), lit("high")), (pmod(hash(col("id")), lit(4)) + 1).cast("int")).as("risk_tier"))
      .write.format("delta").mode("overwrite").save(s"${Common.lake}/accounts")
    println(s"accounts: ${spark.read.format("delta").load(s"${Common.lake}/accounts").count()} rows")
    // create the sink tables up front: two queries creating one table at the same moment would conflict
    spark.createDataFrame(Seq[Alert]()).write.format("delta").mode("overwrite").save(s"${Common.lake}/alerts")
    spark.sql("SELECT CAST(0 AS BIGINT) messages, CAST(0 AS BIGINT) invalid, CAST(0 AS BIGINT) batch_id, CAST(0 AS DOUBLE) invalid_pct, current_timestamp() at")
      .limit(0).write.format("delta").mode("overwrite").save(s"${Common.lake}/quality")
    println("created lake/alerts and lake/quality (empty)")
    spark.stop()
  }
}
