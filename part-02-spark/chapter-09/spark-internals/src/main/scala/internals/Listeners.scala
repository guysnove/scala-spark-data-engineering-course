package internals

import org.apache.spark.scheduler._
import scala.collection.mutable

/** Prints scheduler events as they happen, with the time since the application started. */
class Trace(t0: Long = System.currentTimeMillis()) extends SparkListener {
  private def at = f"${(System.currentTimeMillis() - t0) / 1000.0}%6.1f s"
  override def onJobStart(e: SparkListenerJobStart): Unit =
    println(s"$at  job ${e.jobId} started: stages ${e.stageIds.mkString(", ")}")
  override def onJobEnd(e: SparkListenerJobEnd): Unit =
    println(s"$at  job ${e.jobId} ended: ${e.jobResult.getClass.getSimpleName.stripSuffix("$")}")
  override def onStageSubmitted(e: SparkListenerStageSubmitted): Unit = {
    val s = e.stageInfo
    println(s"$at    stage ${s.stageId} (attempt ${s.attemptNumber()}) submitted: ${s.numTasks} tasks")
  }
  override def onTaskEnd(e: SparkListenerTaskEnd): Unit = e.reason match {
    case org.apache.spark.Success => ()
    case r => println(s"$at      task for partition ${e.taskInfo.partitionId} on executor ${e.taskInfo.executorId} FAILED: ${r.getClass.getSimpleName.stripSuffix("$")}")
  }
  override def onExecutorAdded(e: SparkListenerExecutorAdded): Unit =
    println(s"$at  + executor ${e.executorId} added on ${e.executorInfo.executorHost} (${e.executorInfo.totalCores} core)")
  override def onExecutorRemoved(e: SparkListenerExecutorRemoved): Unit =
    println(s"$at  - executor ${e.executorId} removed: ${e.reason.take(60)}")
}

/** Collects the metrics of every completed stage and prints them as a table. */
class StageReport extends SparkListener {
  case class Row(id: Int, attempt: Int, name: String, tasks: Int, ms: Long, input: Long, shWrite: Long, shRead: Long, spill: Long, gcMs: Long)
  private val rows = mutable.ArrayBuffer.empty[Row]
  private val jobOf = mutable.Map.empty[Int, String]          // stage id -> description of its job
  override def onJobStart(e: SparkListenerJobStart): Unit = synchronized {
    val d = Option(e.properties).flatMap(p => Option(p.getProperty("spark.job.description"))).getOrElse(s"job ${e.jobId}")
    e.stageIds.foreach(jobOf(_) = s"job ${e.jobId}: $d")
  }
  override def onStageCompleted(e: SparkListenerStageCompleted): Unit = synchronized {
    val s = e.stageInfo; val m = s.taskMetrics
    val ms = (for (a <- s.submissionTime; b <- s.completionTime) yield b - a).getOrElse(0L)
    rows += Row(s.stageId, s.attemptNumber(), jobOf.getOrElse(s.stageId, s.name.takeWhile(_ != ' ')), s.numTasks, ms, m.inputMetrics.bytesRead,
      m.shuffleWriteMetrics.bytesWritten, m.shuffleReadMetrics.totalBytesRead, m.memoryBytesSpilled + m.diskBytesSpilled, m.jvmGCTime)
  }
  private def mb(b: Long) = if (b == 0) "-" else if (b < 1024 * 1024) f"${b / 1024.0}%.1f KB" else f"${b / 1048576.0}%.1f MB"
  def print(): Unit = synchronized {
    println(f"${"stage"}%-6s ${"job"}%-26s ${"tasks"}%5s ${"time"}%7s ${"input"}%9s ${"shuffle W"}%10s ${"shuffle R"}%10s ${"spill"}%7s ${"GC"}%6s")
    for (r <- rows.sortBy(r => (r.id, r.attempt)))
      println(f"${r.id.toString + (if (r.attempt > 0) s".${r.attempt}" else "")}%-6s ${r.name.take(26)}%-26s ${r.tasks}%5d ${r.ms / 1000.0}%6.1fs ${mb(r.input)}%9s ${mb(r.shWrite)}%10s ${mb(r.shRead)}%10s ${mb(r.spill)}%7s ${r.gcMs}%4dms")
  }
}
