package mon

import org.apache.spark.sql.execution.streaming.runtime.MemoryStream
import org.apache.spark.sql.functions._
import org.apache.spark.sql.streaming.{StreamingQueryListener, Trigger}

/** State store performance: de-duplicate 4 batches of 150,000 new keys (600,000 keys of state) with the default
  * HDFS-backed state store (state in JVM heap) or RocksDB (state in native memory and local disk).
  *   runMain mon.StateBench hdfs | rocksdb */
object StateBench {
  def main(args: Array[String]): Unit = {
    val provider = args.head
    val spark = Common.session("state-" + provider, provider); import spark.implicits._
    implicit val ctx = spark.sqlContext
    val in = MemoryStream[(String, Long)]
    val q = in.toDF().toDF("key", "n").dropDuplicates("key").writeStream.format("noop").start()
    println(s"state store: ${spark.conf.get("spark.sql.streaming.stateStore.providerClass").split('.').last}")
    for (b <- 0 until 4) {
      in.addData((0 until 150000).map(i => (s"key-$b-$i", i.toLong)))
      val t0 = System.nanoTime(); q.processAllAvailable(); val secs = (System.nanoTime() - t0) / 1e9
      val st = q.lastProgress.stateOperators.head
      val commit = Option(st.customMetrics.get("rocksdbCommitWriteBatchLatency")).map(_ => "").getOrElse("")
      println(f"batch $b: ${secs}%5.1f s   state rows ${st.numRowsTotal}%,8d   memory used ${st.memoryUsedBytes / 1048576.0}%7.1f MB   commit ${st.commitTimeMs}%,5d ms$commit")
    }
    val heap = Runtime.getRuntime; println(f"JVM heap in use after the run: ${(heap.totalMemory - heap.freeMemory) / 1048576.0}%.0f MB")
    q.stop(); spark.stop()
  }
}

/** Throughput and backpressure: the same backlog processed with a small and a large maxOffsetsPerTrigger. Structured
  * Streaming has no automatic backpressure (that was DStreams); you bound each micro-batch with rate limits. */
object Throughput {
  def main(args: Array[String]): Unit = {
    val max = args.head.toInt
    val spark = Common.session("throughput-" + max)
    val rows = scala.collection.mutable.ArrayBuffer[(Long, Long, Long)]()
    spark.streams.addListener(new StreamingQueryListener {
      import StreamingQueryListener._
      def onQueryStarted(e: QueryStartedEvent): Unit = (); def onQueryTerminated(e: QueryTerminatedEvent): Unit = ()
      def onQueryProgress(e: QueryProgressEvent): Unit = synchronized { if (e.progress.numInputRows > 0) rows += ((e.progress.numInputRows, e.progress.batchDuration, e.progress.processedRowsPerSecond.round)) }
    })
    val t0 = System.nanoTime()
    val q = Monitor.kafka(spark, Common.txTopic, max).select(from_json(col("value").cast("string"), Common.txSchema).as("t"))
      .select("t.*").groupBy("account_id").agg(count("*"), sum("amount"))
      .writeStream.outputMode("complete").format("noop").option("checkpointLocation", s"checkpoints/throughput-$max")
      .trigger(Trigger.AvailableNow()).start()
    q.awaitTermination(); Thread.sleep(500)
    val secs = (System.nanoTime() - t0) / 1e9
    println(f"maxOffsetsPerTrigger $max%,6d: ${rows.size}%3d batches, ${rows.map(_._1).sum}%,d rows in $secs%.1f s;  largest batch ${rows.map(_._1).max}%,d rows; " +
      f"batch time min ${rows.map(_._2).min}%,d / max ${rows.map(_._2).max}%,d ms; ${rows.map(_._1).sum / secs}%,.0f rows/s overall")
    spark.stop()
  }
}
