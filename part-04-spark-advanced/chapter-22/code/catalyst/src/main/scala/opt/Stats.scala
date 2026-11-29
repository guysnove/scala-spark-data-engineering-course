package opt

import org.apache.spark.sql.functions._

/** Query statistics and cost-based optimization: tables in the catalog, ANALYZE TABLE, size and row-count estimates,
  * and how CBO uses them to estimate filters and choose a join order. */
object Stats {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("stats")
    spark.sql("CREATE DATABASE IF NOT EXISTS lake")
    for ((t, p) <- Seq("claims" -> Common.claims, "providers" -> Common.providers, "members" -> Common.members))
      spark.read.parquet(p).write.mode("overwrite").saveAsTable(s"lake.$t")
    val q = """SELECT m.plan, p.region, count(*) AS claims, sum(c.amount) AS paid
               FROM lake.claims c JOIN lake.members m ON c.member_id = m.member_id
                                  JOIN lake.providers p ON c.provider_id = p.provider_id
               WHERE p.region = 'North' AND m.birth_year < 1950
               GROUP BY m.plan, p.region"""
    def estimates(label: String): Unit = {
      println(s"-- $label")
      val opt = spark.sql(q).queryExecution.optimizedPlan
      opt.foreach { node =>
        val n = node.nodeName
        if (n == "Join" || n == "Filter" || n == "LogicalRelation") {
          val st = node.stats
          val what = node.simpleString(60).replaceAll("#\\d+L?", "").take(70)
          println(f"  ${what}%-70s size ${st.sizeInBytes}%14s  rows ${st.rowCount.map(_.toString).getOrElse("?")}%9s")
        }
      }
    }
    spark.conf.set("spark.sql.cbo.enabled", "false")
    estimates("no statistics, CBO off: sizes from file sizes; a filter doesn't change the estimate")
    spark.sql("DESCRIBE TABLE EXTENDED lake.providers").filter(col("col_name") === "Statistics").show(truncate = false)
    for (t <- Seq("claims", "members", "providers")) spark.sql(s"ANALYZE TABLE lake.$t COMPUTE STATISTICS FOR ALL COLUMNS")
    println("-- after ANALYZE TABLE ... COMPUTE STATISTICS FOR ALL COLUMNS")
    spark.sql("DESCRIBE TABLE EXTENDED lake.providers").filter(col("col_name") === "Statistics").show(truncate = false)
    spark.sql("DESCRIBE TABLE EXTENDED lake.members birth_year").show(truncate = false)
    spark.conf.set("spark.sql.cbo.enabled", "true"); spark.conf.set("spark.sql.cbo.joinReorder.enabled", "true")
    estimates("with statistics, CBO on: row counts, and filter selectivity from column statistics")
    println("-- join order, CBO off vs on")
    for (cbo <- Seq("false", "true")) {
      spark.conf.set("spark.sql.cbo.enabled", cbo); spark.conf.set("spark.sql.cbo.joinReorder.enabled", cbo)
      println(s"cbo = $cbo"); Common.grep(spark.sql(q).queryExecution.optimizedPlan.toString, "Join ", "Relation lake")
    }
    spark.sql(q).orderBy("plan").show()
    spark.stop()
  }
}
