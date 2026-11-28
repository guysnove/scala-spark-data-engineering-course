package solutions

import org.apache.spark.scheduler._
import org.apache.spark.sql.SparkSession
import scala.collection.mutable

/** Independent C: one key with most of the data makes one task much slower than the others. Find it in the metrics. */
object Skew {
  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder().appName("skew").getOrCreate()
    val sc = spark.sparkContext
    val durations = mutable.Map.empty[Int, mutable.ArrayBuffer[(Int, Long, Long)]]
    sc.addSparkListener(new SparkListener {
      override def onTaskEnd(e: SparkListenerTaskEnd): Unit = synchronized {
        durations.getOrElseUpdate(e.stageId, mutable.ArrayBuffer.empty) +=
          ((e.taskInfo.partitionId, e.taskInfo.duration, Option(e.taskMetrics).map(_.shuffleReadMetrics.recordsRead).getOrElse(0L)))
      }
    })
    // 2,000,000 values: 90% of them have the key "BIG", the rest are spread over 99 small keys
    val data = sc.parallelize(0 until 2000000, 8).map(i => (if (i % 10 != 0) "BIG" else s"k${i % 99}", i.toLong))
    data.groupByKey(8).mapValues(_.toSeq.sorted.takeRight(3)).count()
    Thread.sleep(500)
    for ((stage, ts) <- durations.toSeq.sortBy(_._1)) {
      val d = ts.map(_._2).sorted
      println(f"stage $stage: ${ts.size} tasks, task time min ${d.head}%,d ms, median ${d(d.size / 2)}%,d ms, max ${d.last}%,d ms")
      if (stage > 0) for ((p, ms, recs) <- ts.sortBy(-_._2).take(3)) println(f"   partition $p: $ms%,6d ms, $recs%,9d records read")
    }
    spark.stop()
  }
}
