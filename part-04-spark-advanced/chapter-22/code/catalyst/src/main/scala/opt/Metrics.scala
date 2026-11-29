package opt

import org.apache.spark.scheduler._
import org.apache.spark.sql.SparkSession
import scala.collection.mutable.ArrayBuffer

/** What one task did, from Spark's own task metrics (the numbers the Spark UI shows). Note: for local Parquet reads,
  * the bytes-read metric only counted a fraction of the bytes on this machine, so we report rows read and time instead. */
case class TaskRec(stage: Int, secs: Double, records: Long, inputRecords: Long, shuffleWrite: Long, spillDisk: Long, gcMs: Long)

class Collector extends SparkListener {
  val tasks = ArrayBuffer[TaskRec](); var stages = 0; var jobs = 0
  override def onJobStart(e: SparkListenerJobStart): Unit = synchronized { jobs += 1 }
  override def onStageCompleted(e: SparkListenerStageCompleted): Unit = synchronized { stages += 1 }
  override def onTaskEnd(e: SparkListenerTaskEnd): Unit = synchronized {
    val m = e.taskMetrics
    if (m != null) tasks += TaskRec(e.stageId, (e.taskInfo.finishTime - e.taskInfo.launchTime) / 1000.0,
      m.inputMetrics.recordsRead + m.shuffleReadMetrics.recordsRead, m.inputMetrics.recordsRead,
      m.shuffleWriteMetrics.bytesWritten, m.diskBytesSpilled, m.jvmGCTime)
  }
}

case class Result(label: String, secs: Double, jobs: Int, stages: Int, tasks: Int, rowsRead: Long,
                  shuffleWrite: Long, spillDisk: Long, gcSecs: Double)

object Metrics {
  def measure[A](spark: SparkSession, label: String)(body: => A): (A, Result) = {
    val sc = spark.sparkContext; val c = new Collector
    org.apache.spark.perfcourse.Bus.drain(sc); sc.addSparkListener(c)
    val t0 = System.nanoTime(); val a = body; val secs = (System.nanoTime() - t0) / 1e9
    org.apache.spark.perfcourse.Bus.drain(sc); sc.removeSparkListener(c)
    (a, Result(label, secs, c.jobs, c.stages, c.tasks.size, c.tasks.map(_.inputRecords).sum,
      c.tasks.map(_.shuffleWrite).sum, c.tasks.map(_.spillDisk).sum, c.tasks.map(_.gcMs).sum / 1000.0))
  }
  def header(): Unit =
    println(f"${"what"}%-36s ${"secs"}%6s ${"jobs"}%4s ${"stages"}%6s ${"tasks"}%5s ${"rows read"}%11s ${"shuffle"}%9s ${"spill"}%8s ${"GC s"}%5s")
  def line(r: Result): Unit =
    println(f"${r.label}%-36s ${r.secs}%6.1f ${r.jobs}%4d ${r.stages}%6d ${r.tasks}%5d ${r.rowsRead}%,11d ${Common.mb(r.shuffleWrite)}%9s ${Common.mb(r.spillDisk)}%8s ${r.gcSecs}%5.1f")
}

/** Benchmarking: warm up, repeat, report min and median, and keep the metrics of one measured run.
  * One machine, one data set, the same output sink (noop): change one thing at a time. */
object Bench {
  def run(spark: SparkSession, label: String, warmups: Int = 1, reps: Int = 3)(body: => Unit): Result = {
    (1 to warmups).foreach(_ => body)
    val rs = (1 to reps).map(_ => Metrics.measure(spark, label)(body)._2)
    val ts = rs.map(_.secs).sorted
    println(f"$label%-36s runs: ${ts.map(t => f"$t%.1f").mkString(", ")}%-18s min ${ts.head}%5.1f s   median ${ts(ts.size / 2)}%5.1f s")
    rs.sortBy(_.secs).apply(rs.size / 2)                          // the median run, with its metrics
  }
}
