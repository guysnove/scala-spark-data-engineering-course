package solutions

import stream.{Common, Pipeline}
import org.apache.spark.sql.functions._
import org.apache.spark.sql.streaming.Trigger

/** Independent B: a Kafka sink. Invalid events are also published to a topic, transactions_invalid, keyed by reason,
  * so another team can subscribe to them. The value is a JSON object with the reason, the raw event and where it came from. */
object QuarantineToKafka {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("quarantine-to-kafka")
    val bad = Pipeline.validated(spark).filter(col("reason").isNotNull)
    val q = bad.select(col("reason").as("key"), to_json(struct(col("reason"), col("raw"), col("partition"), col("offset"))).as("value"))
      .writeStream.format("kafka").option("kafka.bootstrap.servers", Common.bootstrap).option("topic", "transactions_invalid")
      .option("checkpointLocation", "checkpoints/quarantine-to-kafka").trigger(Trigger.AvailableNow()).start()
    q.awaitTermination()
    val published = spark.read.format("kafka").option("kafka.bootstrap.servers", Common.bootstrap)
      .option("subscribe", "transactions_invalid").load().count()                  // count what is really on the topic
    println(f"read ${q.recentProgress.map(_.numInputRows).sum}%,d events from transactions; published $published%,d invalid ones to transactions_invalid")
    spark.stop()
  }
}
