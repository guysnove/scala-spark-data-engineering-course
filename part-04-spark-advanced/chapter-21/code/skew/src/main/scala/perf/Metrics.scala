package perf

import org.apache.spark.scheduler._
import org.apache.spark.sql.SparkSession
import scala.collection.mutable.ArrayBuffer

/** What one task did: its stage, when it ran, which core ("slot") it ran on, how many records it read, and what it
  * shuffled and spilled. Taken from Spark's own task metrics, the same numbers the Spark UI shows. */
case class TaskRec(stage: Int, start: Long, end: Long, slot: String, records: Long,
                   shuffleWrite: Long, shuffleRead: Long, spillMem: Long, spillDisk: Long) {
  def secs: Double = (end - start) / 1000.0
}

/** A SparkListener: Spark calls it for every stage and task that finishes. */
class Collector extends SparkListener {
  val tasks = ArrayBuffer[TaskRec](); val stages = ArrayBuffer[StageInfo](); var jobs = 0
  override def onJobStart(e: SparkListenerJobStart): Unit = synchronized { jobs += 1 }
  override def onStageCompleted(e: SparkListenerStageCompleted): Unit = synchronized { stages += e.stageInfo }
  override def onTaskEnd(e: SparkListenerTaskEnd): Unit = synchronized {
    val m = e.taskMetrics
    if (m != null) tasks += TaskRec(e.stageId, e.taskInfo.launchTime, e.taskInfo.finishTime, e.taskInfo.executorId + "/" + e.taskInfo.taskLocality,
      m.inputMetrics.recordsRead + m.shuffleReadMetrics.recordsRead,
      m.shuffleWriteMetrics.bytesWritten, m.shuffleReadMetrics.totalBytesRead, m.memoryBytesSpilled, m.diskBytesSpilled)
  }
}

case class Result(label: String, secs: Double, jobs: Int, stages: Int, tasks: Int, shuffleWrite: Long, shuffleRead: Long,
                  spillDisk: Long, maxTask: Double, medianTask: Double, maxRecords: Long, medianRecords: Long)

object Metrics {
  def median(xs: Seq[Double]): Double = if (xs.isEmpty) 0 else xs.sorted.apply(xs.size / 2)

  /** Run `body`, collecting every stage and task it caused. Returns its value, the summary, and the raw collector. */
  def measure[A](spark: SparkSession, label: String)(body: => A): (A, Result, Collector) = {
    val sc = spark.sparkContext; val c = new Collector
    org.apache.spark.perfcourse.Bus.drain(sc); sc.addSparkListener(c)
    val t0 = System.nanoTime(); val a = body; val secs = (System.nanoTime() - t0) / 1e9
    org.apache.spark.perfcourse.Bus.drain(sc); sc.removeSparkListener(c)
    // the "heaviest" stage: the one whose slowest task took longest. Skew shows up there.
    val heavy = c.tasks.groupBy(_.stage).values.maxByOption(_.map(_.secs).max).getOrElse(ArrayBuffer())
    val r = Result(label, secs, c.jobs, c.stages.size, c.tasks.size, c.tasks.map(_.shuffleWrite).sum, c.tasks.map(_.shuffleRead).sum,
      c.tasks.map(_.spillDisk).sum, heavy.map(_.secs).maxOption.getOrElse(0), median(heavy.map(_.secs).toSeq),
      heavy.map(_.records).maxOption.getOrElse(0L), median(heavy.map(_.records.toDouble).toSeq).toLong)
    (a, r, c)
  }

  def header(): Unit =
    println(f"${"what"}%-34s ${"secs"}%6s ${"jobs"}%4s ${"stages"}%6s ${"tasks"}%5s ${"shuffle write"}%13s ${"spill (disk)"}%12s ${"slowest task: max/median s"}%27s ${"records: max/median"}%21s")
  def line(r: Result): Unit =
    println(f"${r.label}%-34s ${r.secs}%6.1f ${r.jobs}%4d ${r.stages}%6d ${r.tasks}%5d ${Common.mb(r.shuffleWrite)}%13s ${Common.mb(r.spillDisk)}%12s ${f"${r.maxTask}%.1f / ${r.medianTask}%.1f"}%27s ${f"${r.maxRecords}%,d / ${r.medianRecords}%,d"}%21s")

  /** One line per stage: how many tasks, how long the slowest and the typical task took, and how many records each read. */
  def stages(c: Collector): Unit = {
    println(f"${"stage"}%5s ${"tasks"}%5s ${"max s"}%6s ${"median s"}%8s ${"max records"}%12s ${"median records"}%14s ${"shuffle write"}%13s ${"spill"}%8s")
    for ((id, ts) <- c.tasks.groupBy(_.stage).toSeq.sortBy(_._1)) {
      val secs = ts.map(_.secs).toSeq; val recs = ts.map(_.records.toDouble).toSeq
      println(f"$id%5d ${ts.size}%5d ${secs.max}%6.1f ${median(secs)}%8.1f ${recs.max.toLong}%,12d ${median(recs).toLong}%,14d ${Common.mb(ts.map(_.shuffleWrite).sum)}%13s ${Common.mb(ts.map(_.spillDisk).sum)}%8s")
    }
  }

  /** A text timeline of one stage's tasks on the 2 cores: each row is a task, each '#' a slice of time. */
  def timeline(c: Collector, stage: Int, width: Int = 60): Unit = {
    val ts = c.tasks.filter(_.stage == stage).sortBy(_.start)
    val t0 = ts.map(_.start).min; val span = math.max(1L, ts.map(_.end).max - t0)
    ts.zipWithIndex.foreach { case (t, i) =>
      val a = ((t.start - t0) * width / span).toInt; val b = math.max(a + 1, ((t.end - t0) * width / span).toInt)
      println(f"task $i%2d |${" " * a}${"#" * (b - a)}${" " * (width - b)}| ${t.secs}%4.1f s ${t.records}%,10d records")
    }
  }
}
