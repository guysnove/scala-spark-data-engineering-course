package opt

import org.apache.spark.sql.SparkSession

object Common {
  /** A local Spark session: 2 cores, 8 shuffle partitions, a persistent table catalog (Hive metastore in local Derby,
    * so tables keep their statistics between runs), and an event log for the History Server. */
  def session(name: String, extra: Map[String, String] = Map.empty): SparkSession = {
    new java.io.File("data/events").mkdirs()
    val b = SparkSession.builder().appName(name).master("local[2]")
      .config("spark.sql.shuffle.partitions", "8")
      .config("spark.sql.session.timeZone", "UTC")
      .config("spark.sql.files.maxPartitionBytes", "4m")                          // our files are small: 12 read partitions
      .config("spark.ui.showConsoleProgress", "false")
      .config("spark.sql.warehouse.dir", new java.io.File("spark-warehouse").getAbsolutePath)
      .config("spark.eventLog.enabled", "true")
      .config("spark.eventLog.dir", new java.io.File("data/events").getAbsolutePath)
      .enableHiveSupport()
    extra.foreach { case (k, v) => b.config(k, v) }
    val s = b.getOrCreate(); s.sparkContext.setLogLevel("ERROR"); s
  }
  val claims = "data/claims"; val providers = "data/providers"; val members = "data/members"; val sorted = "data/claims_sorted"
  def mb(bytes: Long): String = f"${bytes / 1048576.0}%.1f MB"
  /** Print only the lines of a plan that contain one of `keys` (plans are long; we look for specific operators). */
  def grep(plan: String, keys: String*): Unit =
    plan.split("\n").filter(l => keys.exists(l.contains)).foreach(l => println("  " + l.trim.replaceAll("#\\d+L?", "").take(150)))
}
