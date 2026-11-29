package claims

import org.apache.spark.sql.functions._

/** A join with a range condition: which plan was the member enrolled in ON the date of service? */
object Eligibility {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("eligibility")
    import spark.implicits._
    // SYNTHETIC enrollment periods: each member changes plan on 1 July 2026
    val members = spark.read.parquet("data/members")
    val enrollment = members.select($"member_id", $"plan", lit("2026-01-01").cast("date").as("start"), lit("2026-06-30").cast("date").as("end"))
      .union(members.select($"member_id", when($"plan" === "GOLD", "SILVER").otherwise("GOLD").as("plan"),
                            lit("2026-07-01").cast("date").as("start"), lit("2026-12-31").cast("date").as("end")))
    val claims = spark.read.option("header", "true").csv("data/claims_a").transform(Transforms.fromSystemA)
      .filter($"version" === 1).select("claim_id", "member_id", "service_date", "amount")

    // equality on member_id AND a range on the date
    val cond = claims("member_id") === enrollment("member_id") && claims("service_date").between(enrollment("start"), enrollment("end"))
    val eligible = claims.join(enrollment, cond, "left").select(claims("*"), enrollment("plan"))
    eligible.filter($"claim_id".isin("C00000001", "C00000003", "C00000005", "C00000013")).orderBy("claim_id").show()
    println(f"claims: ${claims.count()}%,d   after the join: ${eligible.count()}%,d   with no plan on that date: ${eligible.filter($"plan".isNull).count()}%,d")
    println(eligible.queryExecution.executedPlan.toString.split("\n").filter(_.contains("Join")).map(_.trim.replaceAll("#\\d+", "").take(110)).mkString("\n"))
    Common.time("eligibility join (equality + range)")(eligible.count())

    // Without the equality, Spark can only compare every claim with every period
    val rangeOnly = claims.limit(20000).join(enrollment, claims("service_date").between(enrollment("start"), enrollment("end")))
    println(rangeOnly.queryExecution.executedPlan.toString.split("\n").filter(_.contains("Join")).map(_.trim.replaceAll("#\\d+", "").take(110)).mkString("\n"))
    Common.time("range only, 20,000 claims x 10,000 periods")(println(f"   rows: ${rangeOnly.count()}%,d"))
    spark.stop()
  }
}
