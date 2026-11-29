package stream

import java.time.Duration
import java.util.Properties
import org.apache.kafka.clients.consumer.{ConsumerConfig, KafkaConsumer}
import org.apache.kafka.common.serialization.StringDeserializer
import scala.jdk.CollectionConverters._

/** Kafka consumers in plain Scala: two consumers in one consumer group share the topic's partitions; each reads its
  * partitions from the group's committed offsets, and commits what it has processed. */
object Consumers {
  def consumer(name: String, group: String): KafkaConsumer[String, String] = {
    val p = new Properties()
    p.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, Common.bootstrap); p.put(ConsumerConfig.GROUP_ID_CONFIG, group)
    p.put(ConsumerConfig.CLIENT_ID_CONFIG, name)
    p.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, classOf[StringDeserializer].getName)
    p.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, classOf[StringDeserializer].getName)
    p.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest")        // a new group starts at the beginning
    p.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, "false")          // we commit after processing
    p.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, "500")
    new KafkaConsumer[String, String](p)
  }
  def main(args: Array[String]): Unit = {
    val group = args.headOption.getOrElse("fraud-checks"); val limit = if (args.length > 1) args(1).toInt else 1000
    val read = new java.util.concurrent.atomic.AtomicInteger(0)
    // each consumer runs in its own thread, polling in a loop, as it would in its own process
    val threads = (1 to 2).map { i => new Thread(() => {
      val c = consumer(s"consumer-$i", group); c.subscribe(java.util.List.of(Common.topic))
      var mine = 0; var first = true; val deadline = System.currentTimeMillis() + 30000
      while (read.get() < limit && System.currentTimeMillis() < deadline) {
        val records = c.poll(Duration.ofMillis(200)).asScala.toSeq
        for (r <- records) {
          if (first) { println(f"consumer-$i: first record from partition ${r.partition}, offset ${r.offset}%5d, key ${r.key}"); first = false }
          mine += 1; read.incrementAndGet()
        }
        if (records.nonEmpty) {                                         // commit the next offset to read, per partition
          val next = records.groupBy(r => new org.apache.kafka.common.TopicPartition(r.topic, r.partition))
            .map { case (tp, rs) => tp -> new org.apache.kafka.clients.consumer.OffsetAndMetadata(rs.map(_.offset).max + 1) }
          c.commitSync(next.asJava)
        }
      }
      println(s"consumer-$i: assigned partitions ${c.assignment().asScala.map(_.partition).toSeq.sorted.mkString(", ")}; read $mine")
      c.close()
    }) }
    threads.foreach(_.start()); threads.foreach(_.join())
  }
}
