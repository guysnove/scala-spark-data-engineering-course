package opt

import org.apache.spark.sql.functions._

/** One query through Catalyst's four phases: parsed (unresolved) logical plan, analyzed plan, optimized plan, physical plan. */
object Plans {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("plans")
    spark.read.parquet(Common.claims).createOrReplaceTempView("claims")
    spark.read.parquet(Common.providers).createOrReplaceTempView("providers")
    val q = spark.sql("""
      SELECT p.region, count(*) AS claims, sum(c.amount) AS paid
      FROM claims c JOIN providers p ON c.provider_id = p.provider_id
      WHERE c.status = 'PAID' AND c.service_date >= date'2026-01-01' AND 1 + 1 = 2
      GROUP BY p.region""")
    val qe = q.queryExecution
    println("== 1. parsed logical plan (unresolved: names are just text)"); println(qe.logical)
    println("== 2. analyzed logical plan (resolved against the catalog: columns, types, ids)"); println(qe.analyzed)
    println("== 3. optimized logical plan (after Catalyst's rules)"); println(qe.optimizedPlan)
    println("== 4. physical plan (how it will run)"); println(qe.executedPlan)
    println("== the analyzer rejects what it can't resolve")
    try spark.sql("SELECT regoin FROM providers").collect()
    catch { case e: org.apache.spark.sql.AnalysisException => println(e.getMessage.split("\n").head.take(160)) }
    println("== explain(\"formatted\"): the physical plan as a numbered outline")
    q.explain("formatted")
    q.show()
    spark.stop()
  }
}
