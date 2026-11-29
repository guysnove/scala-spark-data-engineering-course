package mon

import org.apache.spark.sql.streaming.StreamingQueryListener
import org.apache.spark.sql.streaming.StreamingQueryListener._

/** Monitoring: after every micro-batch, one JSON line per query in logs/metrics.jsonl (what a metrics system would ingest),
  * and a compact line on the console. Lag = latest offsets available - offsets processed, summed over partitions. */
class Metrics extends StreamingQueryListener {
  private val out = { new java.io.File("logs").mkdirs(); new java.io.FileWriter("logs/metrics.jsonl", true) }
  private def total(json: String): Long = if (json == null || json == "null") 0L
    else "\"\\d+\":(\\d+)".r.findAllMatchIn(json).map(_.group(1).toLong).sum
  def onQueryStarted(e: QueryStartedEvent): Unit = ()
  def onQueryTerminated(e: QueryTerminatedEvent): Unit = e.exception.foreach(x => println(s"query ${e.id.toString.take(8)} failed: ${x.take(90)}"))
  def onQueryProgress(e: QueryProgressEvent): Unit = synchronized {
    val p = e.progress
    // over every source of the query; unknown (-1) when Spark hasn't fetched the latest offsets yet (first batch after a start)
    val lag = if (p.sources.exists(s => s.latestOffset == null || s.latestOffset == "null")) -1L
              else p.sources.map(s => total(s.latestOffset) - total(s.endOffset)).sum
    val st = p.stateOperators.headOption
    val line = s"""{"query":"${p.name}","batch":${p.batchId},"rows":${p.numInputRows},"input_rps":${p.inputRowsPerSecond.round},""" +
      s""""processed_rps":${p.processedRowsPerSecond.round},"duration_ms":${p.batchDuration},"lag":$lag,""" +
      s""""state_rows":${st.map(_.numRowsTotal).getOrElse(0L)},"state_mb":${st.map(s => s.memoryUsedBytes / 1048576.0).map(m => f"$m%.2f").getOrElse("0")},""" +
      s""""watermark":"${Option(p.eventTime.get("watermark")).getOrElse("")}"}"""
    out.write(line + "\n"); out.flush()
    if (p.numInputRows > 0)
      println(f"${p.name}%-12s batch ${p.batchId}%2d: ${p.numInputRows}%,6d rows ${p.batchDuration}%,6d ms  lag ${lag}%,6d  state rows ${st.map(_.numRowsTotal).getOrElse(0L)}%,7d")
  }
}
