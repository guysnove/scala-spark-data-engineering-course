package stream

import org.apache.spark.sql.functions._
import org.apache.spark.sql.streaming.Trigger

/** A first Structured Streaming query: Kafka as a streaming DataFrame, its columns, the JSON parsed with a schema,
  * written to the console. Trigger.AvailableNow: process everything available now, in micro-batches, then stop. */
object FirstStream {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("first-stream")
    val raw = spark.readStream.format("kafka")
      .option("kafka.bootstrap.servers", Common.bootstrap).option("subscribe", Common.topic)
      .option("startingOffsets", "earliest")
      .option("maxOffsetsPerTrigger", 1000)                          // at most 1,000 records per micro-batch
      .load()
    println(s"isStreaming: ${raw.isStreaming}"); raw.printSchema()
    val progress = scala.collection.mutable.ArrayBuffer[String]()          // a listener: Spark calls it after every micro-batch
    spark.streams.addListener(new org.apache.spark.sql.streaming.StreamingQueryListener {
      def onQueryStarted(e: org.apache.spark.sql.streaming.StreamingQueryListener.QueryStartedEvent): Unit = ()
      def onQueryTerminated(e: org.apache.spark.sql.streaming.StreamingQueryListener.QueryTerminatedEvent): Unit = ()
      def onQueryProgress(e: org.apache.spark.sql.streaming.StreamingQueryListener.QueryProgressEvent): Unit = {
        val p = e.progress; val s = p.sources.head
        progress.synchronized { progress += f"batch ${p.batchId}: ${p.numInputRows}%,6d rows  ${s.startOffset} -> ${s.endOffset}" }
      }
    })
    val parsed = raw.select(col("partition"), col("offset"), from_json(col("value").cast("string"), Common.schema).as("t")).select("partition", "offset", "t.*")
    val q = parsed.select("partition", "offset", "txn_id", "account_id", "amount", "currency", "event_time")
      .writeStream.format("console").option("numRows", 2).option("truncate", false)
      .trigger(Trigger.AvailableNow()).option("checkpointLocation", "checkpoints/first-stream").start()
    q.awaitTermination()
    Thread.sleep(1000)                                                       // let the last progress event arrive
    println("-- what each micro-batch did: rows, and the offsets it read (from -> to, per partition)")
    progress.foreach(println)
    spark.stop()
  }
}
