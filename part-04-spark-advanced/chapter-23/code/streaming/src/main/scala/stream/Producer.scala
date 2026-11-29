package stream

import java.util.Properties
import org.apache.kafka.clients.producer.{KafkaProducer, ProducerConfig, ProducerRecord, RecordMetadata}
import org.apache.kafka.common.serialization.StringSerializer
import scala.util.Random

/** A Kafka producer in plain Scala: synthetic card transactions (no real people), keyed by account so each account's
  * events stay in order on one partition. Planted problems: invalid amounts, missing accounts, unknown currencies,
  * malformed JSON, and some events that arrive late (event time minutes behind).
  *   runMain stream.Producer <count> <seed> <start-time ISO> [eventsPerSecond]  */
object Producer {
  def main(args: Array[String]): Unit = {
    val count = args(0).toInt; val rnd = new Random(args(1).toLong); val start = java.time.Instant.parse(args(2))
    val perSecond = if (args.length > 3) args(3).toInt else 0                // 0 = as fast as possible
    val props = new Properties()
    props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, Common.bootstrap)
    props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, classOf[StringSerializer].getName)
    props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, classOf[StringSerializer].getName)
    props.put(ProducerConfig.ACKS_CONFIG, "all")                             // wait until the write is durable
    props.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, "true")              // retries can't create duplicates in the log
    props.put(ProducerConfig.LINGER_MS_CONFIG, "5")                          // batch for up to 5 ms
    val producer = new KafkaProducer[String, String](props)
    val merchants = Seq("GROCER" -> "food", "FUEL" -> "transport", "AIRLINE" -> "travel", "PHARMACY" -> "health", "BOOKS" -> "retail", "CAFE" -> "food")
    var shown = 0; val perPartition = scala.collection.mutable.Map[Int, Int]().withDefaultValue(0)
    val futures = scala.collection.mutable.ArrayBuffer[java.util.concurrent.Future[RecordMetadata]]()
    val t0 = System.nanoTime()
    for (i <- 1 to count) {
      val account = f"A${rnd.nextInt(200) + 1}%04d"; val (m, cat) = merchants(rnd.nextInt(merchants.size))
      val lateBy = if (rnd.nextInt(100) < 3) 300 + rnd.nextInt(300) else 0     // 3% arrive 5-10 minutes late
      val time = start.plusMillis(i * 100L - lateBy * 1000L)
      val k = rnd.nextInt(200)
      val amount = if (k == 0) "-12.50" else f"${1 + rnd.nextInt(30000) / 100.0}%.2f"
      val accountJson = if (k == 1) "null" else "\"" + account + "\""
      val currency = if (k == 2) "XYZ" else Seq("EUR", "EUR", "EUR", "USD", "GBP")(rnd.nextInt(5))
      val id = f"T${args(1)}%s-$i%06d"
      val value = if (k == 3) s"""{"txn_id":"$id","account_id":"$account","amount":""" // truncated: malformed JSON
                  else s"""{"txn_id":"$id","account_id":$accountJson,"merchant":"$m-${rnd.nextInt(50)}","category":"$cat","amount":$amount,"currency":"$currency","country":"${Seq("NL", "DE", "FR", "BE")(rnd.nextInt(4))}","event_time":"$time"}"""
      val sent = producer.send(new ProducerRecord(Common.topic, account, value))     // asynchronous: batched by the client
      if (shown < 4) { val meta: RecordMetadata = sent.get()                         // wait for the first few, to show where they went
        println(f"sent key=$account%-6s -> partition ${meta.partition}, offset ${meta.offset}%5d: ${value.take(80)}..."); shown += 1 }
      futures += sent
      if (perSecond > 0) { val due = i * 1e9 / perSecond; val now = System.nanoTime() - t0; if (now < due) Thread.sleep(((due - now) / 1e6).toLong) }
    }
    producer.flush(); futures.foreach(f => perPartition(f.get().partition) += 1)   // every write acknowledged
    producer.close()
    println(f"sent $count%,d events in ${(System.nanoTime() - t0) / 1e9}%.1f s; per partition: ${perPartition.toSeq.sorted.map { case (p, n) => s"$p=$n" }.mkString(", ")}")
  }
}
