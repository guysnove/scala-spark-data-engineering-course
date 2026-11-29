package solutions

import dq._

/** Guided 4: add a business rule to the contract (as data, not code) and see what it finds. */
object NewRule {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("new-rule", delta = false)
    val base = Contract.load("contracts/claims.v1.json")
    val c = base.copy(rules = base.rules :+ RowRule("billed_plausible", "accuracy", "warn", "billed <= 2000"))
    val raw = spark.read.option("primitivesAsString", "true").json("data/incoming/claims_2026-11-01")
    val o = Validator.validate(spark, raw, c, "2026-11-01")
    o.ruleStats.filter("rule = 'billed_plausible' OR failed > 0").orderBy(org.apache.spark.sql.functions.desc("failed")).show(false)
    println(s"valid rows: ${o.valid.count()} (a warn rule flags rows but does not reject them)")
    spark.stop()
  }
}
