package cdc

import org.apache.spark.sql.functions._

/** Delta table maintenance after a week of small incremental writes: files, OPTIMIZE, VACUUM, and time travel. */
object Maintenance {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("maintenance")
    def detail(t: String) = spark.sql(s"DESCRIBE DETAIL $t").select("numFiles", "sizeInBytes").first()
    println("-- every MERGE writes new files; small batches leave many small files")
    for (t <- Seq("silver.claims_current", "silver.claims_history")) { val d = detail(t); println(f"$t%-24s ${d.getLong(0)}%4d files, ${d.getLong(1) / 1024}%,7d KB") }
    println("-- time travel: the current table after each version (every MERGE is a version)")
    spark.sql("DESCRIBE HISTORY silver.claims_current").select("version", "operation", "operationMetrics.numTargetRowsInserted", "operationMetrics.numTargetRowsUpdated")
      .orderBy("version").show(false)
    val v = spark.sql("DESCRIBE HISTORY silver.claims_current").filter("operation = 'MERGE'").agg(min("version")).first().getLong(0)
    println(s"-- CL0000007 as of version $v (after the first batch) and now")
    spark.sql(s"SELECT 'version $v' AS as_of, claim_id, status, amount, lsn FROM silver.claims_current VERSION AS OF $v WHERE claim_id = 'CL0000007' " +
      "UNION ALL SELECT 'now', claim_id, status, amount, lsn FROM silver.claims_current WHERE claim_id = 'CL0000007'").show(false)
    Common.time("OPTIMIZE silver.claims_history") { spark.sql("OPTIMIZE silver.claims_history ZORDER BY (claim_id)").select("metrics.numFilesAdded", "metrics.numFilesRemoved").show(false) }
    val d = detail("silver.claims_history"); println(f"after OPTIMIZE: ${d.getLong(0)} files, ${d.getLong(1) / 1024}%,d KB (the old files stay on disk until VACUUM)")
    spark.conf.set("spark.databricks.delta.retentionDurationCheck.enabled", "false")    // demo only: allow 0 hours
    spark.sql("VACUUM silver.claims_history RETAIN 0 HOURS").show(false)
    println("VACUUM removed files no longer referenced; time travel to versions before it is no longer possible. The default keeps 7 days.")
    spark.stop()
  }
}
