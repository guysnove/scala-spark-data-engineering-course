package solutions

import org.apache.spark.scheduler._
import org.apache.spark.sql.SparkSession
import scala.collection.mutable

/** Independent A: a listener that reports, per executor, how many tasks it ran and how long they took. */
class PerExecutorListener extends SparkListener {
  private val stats = mutable.Map.empty[String, (Int, Long)].withDefaultValue((0, 0L))
  override def onTaskEnd(e: SparkListenerTaskEnd): Unit = synchronized {
    val (n, ms) = stats(e.taskInfo.executorId); stats(e.taskInfo.executorId) = (n + 1, ms + e.taskInfo.duration)
  }
  def print(): Unit = synchronized {
    for ((id, (n, ms)) <- stats.toSeq.sortBy(_._1)) println(f"executor $id%-3s tasks $n%3d   task time ${ms / 1000.0}%6.1f s")
  }
}

object PerExecutor {
  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder().appName("per-executor").getOrCreate()
    val l = new PerExecutorListener; spark.sparkContext.addSparkListener(l)
    val n = spark.read.option("header", "true").csv("data/sales").groupBy("store").count().count()
    Thread.sleep(500); println(s"$n stores"); l.print()
    spark.stop()
  }
}
