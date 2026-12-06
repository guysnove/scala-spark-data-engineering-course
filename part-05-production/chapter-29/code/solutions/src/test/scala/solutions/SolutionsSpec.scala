package solutions

import cloud.{Args, SparkTestSuite, Transform}
import obs.{DayProfile, Slo}
import org.apache.spark.sql.functions._

class SolutionsSpec extends SparkTestSuite {
  test("A: an amount in cents is quarantined as 'amount above maximum'; a normal amount is not") {
    val v = Plausibility.flag(Transform.validate(Transform.parse(rawRows(
      Seq("C1", "1", "M00001", "2026-10-01", "143830", "PAID", "2026-11-04 04:17:00"),     // $1,438.30 sent as cents
      Seq("C2", "1", "M00002", "2026-10-01", "1438.30", "PAID", "2026-11-04 04:17:00"))), "2026-11-04"))
    val issues = v.select("claim_id", "issues").collect().map(r => r.getString(0) -> r.getSeq[String](1)).toMap
    assert(issues("C1") == Seq("amount above maximum")); assert(issues("C2").isEmpty)
  }
  test("A: on the real incident file, the rule keeps most cents amounts out of silver") {
    val f = sys.env.getOrElse("INCIDENT_FILE", "")
    assume(f.nonEmpty && new java.io.File(f).exists, "set INCIDENT_FILE to data/incident/claims_2026-11-04.csv")
    val raw = spark.read.option("header", "true").schema(cloud.Schemas.raw).csv(f).withColumn("source_file", lit("claims_2026-11-04.csv"))
    val v = Plausibility.flag(Transform.validate(Transform.parse(raw), "2026-11-04"))
    val n = v.count(); val q = v.filter(size(col("issues")) > 0).count(); val flagged = v.filter(array_contains(col("issues"), "amount above maximum")).count()
    info(f"rows $n%,d · quarantined $q%,d (${100.0 * q / n}%.1f%%) · of which 'amount above maximum' $flagged%,d")
    assert(q.toDouble / n > Slo().maxQuarantineCrit, "the quarantine_rate check would now be CRITICAL, before silver changes")
  }
  test("B: a cold daily run judged against daily runs passes; against warm multi-day runs it was a false WARNING") {
    def p(d: String, ms: Long) = DayProfile(d, 300000, 297000, 3000, 1250, ms)
    val today = p("2026-11-05", 54990)                                                     // the real day-5 load: 55.0 s
    val history = Seq(p("2026-11-02", 29588) -> "600154230024492-day_2", p("2026-11-03", 25880) -> "600154230024492-day_3",
                      p("2026-11-04", 56276) -> "352121466386566-load")                    // real run_log values
    val fair = FairBaseline.duration(today, "748253190604290-load", history)
    assert(fair.ok, fair.toString); info(fair.detail)
    assert(!obs.Checks.duration(today, history.take(2).map(_._1), Slo()).ok)               // warm baseline: WARNING
  }
  test("C: a run without a day, or with an impossible one, fails before Spark starts") {
    assert(DayArg(Args.parse(Array("--day=2026-11-05"))) == "2026-11-05")
    for (bad <- Seq(Array("--day="), Array("--day=2026-13-01"), Array[String]()))
      assert(intercept[Exception](DayArg(Args.parse(bad))).getMessage.nonEmpty)
  }
}
