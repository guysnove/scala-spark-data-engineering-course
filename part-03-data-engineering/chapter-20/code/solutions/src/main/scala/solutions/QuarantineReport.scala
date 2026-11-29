package solutions

import org.apache.spark.sql.functions._

/** Independent C: which rules reject the most rows, per dataset? From the quarantine tables the framework writes. */
object QuarantineReport {
  def main(args: Array[String]): Unit = {
    val spark = fw.Common.session("quarantine-report")
    for (t <- spark.catalog.listTables("dev_quarantine").collect().map(_.name)) {
      val q = spark.table(s"dev_quarantine.$t")
      println(s"-- dev_quarantine.$t: ${q.count()} rows from ${q.select("run_id").distinct().count()} runs")
      q.select(explode(col("errors")).as("rule")).groupBy("rule").count().orderBy(desc("count")).show(false)
      q.select(col("errors"), col("row")).show(2, false)
    }
    spark.stop()
  }
}
