package lake

import java.io.File
import scala.util.Try

/** Table maintenance: many small commits, checkpoints, OPTIMIZE (compaction), ZORDER for data skipping, VACUUM. */
object DeltaMaintenance {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("delta-maintenance")
    spark.sql("CREATE DATABASE IF NOT EXISTS demo")
    spark.sql("DROP TABLE IF EXISTS demo.events")
    val where = new File("spark-warehouse/demo.db/events").getAbsolutePath
    val orders = spark.read.parquet("data/history/orders").cache()
    // a streaming-like source: 30 small batches, one commit each, 2 files per commit
    Common.time("30 small appends")((0 until 30).foreach { i =>
      orders.filter(s"hash(order_id) % 30 = $i OR hash(order_id) % 30 = -$i").repartition(2).write.format("delta").mode("append").saveAsTable("demo.events")
    })
    def detail() = { val d = spark.sql("DESCRIBE DETAIL demo.events").first(); f"${d.getAs[Long]("numFiles")}%,d files, ${d.getAs[Long]("sizeInBytes") / 1e6}%.1f MB" }
    println(s"table: ${detail()}")
    val log = new File(where, "_delta_log").listFiles().map(_.getName).filterNot(_.startsWith(".")).sorted
    println(s"_delta_log: ${log.count(_.endsWith(".json"))} JSON commits; checkpoints: ${log.filter(_.contains("checkpoint")).mkString(", ")}")
    def query() = Common.time("  query one customer")(spark.sql("SELECT count(*), sum(amount) FROM demo.events WHERE customer_id = 'C04242'").collect())
    def scanned(): String = {                                   // AQE off for this one query, so the scan node is easy to find
      spark.conf.set("spark.sql.adaptive.enabled", "false")
      val df = spark.sql("SELECT sum(amount) FROM demo.events WHERE customer_id = 'C04242'"); df.collect()
      val m = df.queryExecution.executedPlan.collect { case s: org.apache.spark.sql.execution.FileSourceScanExec => s }.head.metrics
      spark.conf.set("spark.sql.adaptive.enabled", "true")
      val total = spark.sql("DESCRIBE DETAIL demo.events").first().getAs[Long]("numFiles")
      f"  files read: ${m("numFiles").value} of $total, ${m("filesSize").value / 1e6}%.1f MB"
    }
    query(); query(); println(scanned())

    println("\n-- OPTIMIZE: compact small files into bigger ones")
    spark.sql("OPTIMIZE demo.events").selectExpr("metrics.numFilesRemoved", "metrics.numFilesAdded").show()
    println(s"table: ${detail()}"); query(); println(scanned())

    println("\n-- OPTIMIZE ZORDER BY customer_id: cluster rows so min/max statistics can skip files")
    spark.conf.set("spark.databricks.delta.optimize.maxFileSize", 2L * 1024 * 1024)   // smaller files, so skipping is visible on a laptop
    spark.sql("OPTIMIZE demo.events ZORDER BY (customer_id)").selectExpr("metrics.numFilesRemoved", "metrics.numFilesAdded").show()
    println(s"table: ${detail()}"); query(); println(scanned())

    println("\n-- VACUUM: delete files no longer referenced by the table, older than the retention period")
    val onDisk = () => new File(where).listFiles().count(_.getName.endsWith(".parquet"))
    println(s"parquet files on disk: ${onDisk()} (the table uses ${spark.sql("DESCRIBE DETAIL demo.events").first().getAs[Long]("numFiles")})")
    spark.sql("VACUUM demo.events DRY RUN").show(3, truncate = false)
    println("VACUUM RETAIN 0 HOURS -> " + Try(spark.sql("VACUUM demo.events RETAIN 0 HOURS").collect()).fold(e => "REFUSED: " + e.getMessage.linesIterator.next().take(100), _ => "ok"))
    spark.conf.set("spark.databricks.delta.retentionDurationCheck.enabled", "false")     // only for this demo!
    spark.sql("VACUUM demo.events RETAIN 0 HOURS").collect()
    println(s"after VACUUM: parquet files on disk: ${onDisk()}")
    println("count(*) as of version 5 -> " + spark.sql("SELECT count(*) FROM demo.events VERSION AS OF 5").first().getLong(0) + " rows (answered from the log's statistics, no files read)")
    println("time travel to version 5 -> " + Try(spark.sql("SELECT sum(amount) FROM demo.events VERSION AS OF 5").collect()).fold(e => "FAILS: " + e.getMessage.linesIterator.next().take(90), r => s"sum ${r.head.get(0)}"))
    spark.stop()
  }
}
