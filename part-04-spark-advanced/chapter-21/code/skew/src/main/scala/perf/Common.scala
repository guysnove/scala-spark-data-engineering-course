package perf

import org.apache.spark.sql.SparkSession

object Common {
  /** A local Spark session: 2 cores, 8 shuffle partitions, and an event log, so the Spark UI can be replayed
    * afterwards by the History Server (conf/history.properties). `extra` sets options that must be fixed at start. */
  def session(name: String, extra: Map[String, String] = Map.empty): SparkSession = {
    new java.io.File("data/events").mkdirs()
    val b = SparkSession.builder().appName(name).master("local[2]")
      .config("spark.sql.shuffle.partitions", "8")
      .config("spark.sql.session.timeZone", "UTC")
      .config("spark.sql.files.maxPartitionBytes", "4m")                          // our files are small: read them as 12 partitions
      .config("spark.ui.showConsoleProgress", "false")
      .config("spark.eventLog.enabled", "true")                                   // record every job, stage and task...
      .config("spark.eventLog.dir", new java.io.File("data/events").getAbsolutePath)  // ...here, for the History Server
    extra.foreach { case (k, v) => b.config(k, v) }
    val s = b.getOrCreate(); s.sparkContext.setLogLevel("ERROR"); s
  }
  val claims = "data/claims"; val providers = "data/providers"; val claimsByMonth = "data/claims_by_month"
  def files(path: String): Seq[java.io.File] = {
    def walk(f: java.io.File): Seq[java.io.File] = if (f.isDirectory) f.listFiles().toSeq.flatMap(walk) else Seq(f)
    walk(new java.io.File(path)).filter(f => f.getName.startsWith("part-"))
  }
  def mb(bytes: Long): String = f"${bytes / 1048576.0}%.1f MB"
}
