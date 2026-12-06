package obs

import java.util.concurrent.ConcurrentLinkedQueue
import scala.collection.concurrent.TrieMap
import scala.jdk.CollectionConverters._
import org.apache.spark.Success
import org.apache.spark.scheduler._

/** Spark execution metrics, collected while the job runs: what the Spark UI shows, kept as data.
  * One row per completed stage. `phase` is the job description the pipeline sets before each step
  * (spark.sparkContext.setJobDescription("merge")), so every stage is attributed to the step that caused it.
  *
  * Register it before the work: spark.sparkContext.addSparkListener(metrics). The listener bus delivers events
  * asynchronously, so call awaitQuiet() before reading rows(). */
final case class StageRow(phase: String, stageId: Int, attempt: Int, name: String, tasks: Int, failedTasks: Int,
                          durationMs: Long, executorRunMs: Long, executorCpuMs: Long, gcMs: Long,
                          inputBytes: Long, inputRecords: Long, outputBytes: Long,
                          shuffleReadBytes: Long, shuffleWriteBytes: Long,
                          spillMemoryBytes: Long, spillDiskBytes: Long, peakExecutionMemory: Long)

object StageMetrics {
  /** Column names of ops.stage_metrics, in StageRow's order (snake_case, like every other table). */
  val columns: Seq[String] = Seq("phase", "stage_id", "attempt", "name", "tasks", "failed_tasks", "duration_ms", "executor_run_ms",
    "executor_cpu_ms", "gc_ms", "input_bytes", "input_records", "output_bytes", "shuffle_read_bytes", "shuffle_write_bytes",
    "spill_memory_bytes", "spill_disk_bytes", "peak_execution_memory")
}

class StageMetrics extends SparkListener {
  private val phaseOf = TrieMap[Int, String]()          // stage id -> phase (job description)
  private val failed = TrieMap[(Int, Int), Int]()       // (stage, attempt) -> failed tasks
  private val done = new ConcurrentLinkedQueue[StageRow]()
  @volatile private var submitted = 0
  @volatile private var completed = 0

  override def onStageSubmitted(e: SparkListenerStageSubmitted): Unit = {
    val p = Option(e.properties).flatMap(x => Option(x.getProperty("spark.job.description"))).getOrElse("other")
    phaseOf.put(e.stageInfo.stageId, p); synchronized { submitted += 1 }
  }

  override def onTaskEnd(e: SparkListenerTaskEnd): Unit =
    if (e.reason != Success) failed.updateWith((e.stageId, e.stageAttemptId))(n => Some(n.getOrElse(0) + 1))

  override def onStageCompleted(e: SparkListenerStageCompleted): Unit = {
    val i = e.stageInfo; val m = i.taskMetrics
    val duration = (for (s <- i.submissionTime; c <- i.completionTime) yield c - s).getOrElse(0L)
    done.add(StageRow(phaseOf.getOrElse(i.stageId, "other"), i.stageId, i.attemptNumber(), i.name.takeWhile(_ != ' '), i.numTasks,
      failed.getOrElse((i.stageId, i.attemptNumber()), 0), duration,
      m.executorRunTime, m.executorCpuTime / 1000000, m.jvmGCTime,
      m.inputMetrics.bytesRead, m.inputMetrics.recordsRead, m.outputMetrics.bytesWritten,
      m.shuffleReadMetrics.totalBytesRead, m.shuffleWriteMetrics.bytesWritten,
      m.memoryBytesSpilled, m.diskBytesSpilled, m.peakExecutionMemory))
    synchronized { completed += 1 }
  }

  /** Wait (at most `ms`) until every submitted stage has reported completion. */
  def awaitQuiet(ms: Long = 10000): Unit = {
    val end = System.currentTimeMillis() + ms
    while (synchronized(completed < submitted) && System.currentTimeMillis() < end) Thread.sleep(50)
  }

  def rows: Seq[StageRow] = done.asScala.toSeq.sortBy(r => (r.stageId, r.attempt))

  /** Totals per phase: the numbers a person compares between two runs. */
  def byPhase: Seq[(String, Int, Long, Long, Long, Long)] =
    rows.groupBy(_.phase).toSeq.map { case (p, rs) =>
      (p, rs.size, rs.map(_.executorRunMs).sum, rs.map(_.shuffleWriteBytes).sum, rs.map(_.spillDiskBytes).sum, rs.map(_.inputBytes).sum)
    }.sortBy(_._1)
}
