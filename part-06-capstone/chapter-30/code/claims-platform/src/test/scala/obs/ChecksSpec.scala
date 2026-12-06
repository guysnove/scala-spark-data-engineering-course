package obs

import org.scalatest.funsuite.AnyFunSuite

/** The SLO checks, with no Spark: each is a function of measurements. */
class ChecksSpec extends AnyFunSuite {
  private def day(d: String, rows: Long = 300000, q: Long = 3000, mean: Double = 1250.0, ms: Long = 30000, silver: Double = 1252.0) =
    DayProfile(d, rows, rows - q, q, mean, ms, Some(silver))
  private val history = Seq(day("2026-11-01"), day("2026-11-02", mean = 1240), day("2026-11-03", mean = 1260))
  private def statuses(cs: Seq[Check]) = cs.map(c => c.name -> c.status).toMap

  test("a normal day passes every check") {
    val cs = Checks.all("2026-11-04", history :+ day("2026-11-04", mean = 1255))
    assert(cs.size == 7); assert(cs.forall(_.ok), cs.filterNot(_.ok).mkString("\n"))
  }
  test("a missing day fails freshness, and nothing else is judged") {
    val cs = Checks.all("2026-11-05", history)
    assert(statuses(cs) == Map("freshness" -> "CRITICAL")); assert(cs.head.observed == "latest day loaded: 2026-11-03")
  }
  test("amounts sent in cents: the job would be green, the mean_amount check is not") {
    val cs = statuses(Checks.all("2026-11-04", history :+ day("2026-11-04", mean = 125000)))
    assert(cs("mean_amount") == "CRITICAL"); assert(cs("quarantine_rate") == "OK"); assert(cs("reconciliation") == "OK")
  }
  test("quarantine rate: 1% OK, 3% warning, 8% critical") {
    def at(q: Long) = Checks.quarantineRate(day("d", q = q), Slo()).status
    assert(at(3000) == "OK"); assert(at(9000) == "WARNING"); assert(at(24000) == "CRITICAL")
  }
  test("reconciliation fails when a row is lost") {
    assert(!Checks.reconciliation(DayProfile("d", 100, 90, 9, 1.0, 1)).ok)
  }
  test("volume: ±30% of the median is fine; half the rows is a warning") {
    assert(Checks.volume(day("d", rows = 250000), history, Slo()).ok)
    assert(Checks.volume(day("d", rows = 150000), history, Slo()).status == "WARNING")
  }
  test("duration: a run 2x slower than the recent median is a performance regression (warning)") {
    val c = Checks.duration(day("d", ms = 61000), history, Slo())
    assert(c.status == "WARNING"); assert(c.threshold == "≤ 45.0 s")
  }
  test("the first day has no history: drift checks pass and say so") {
    val cs = Checks.all("2026-11-01", Seq(day("2026-11-01")))
    assert(cs.forall(_.ok)); assert(cs.find(_.name == "mean_amount").get.detail == "first day: baseline only")
  }
  test("the day being judged is never part of its own baseline") {
    val c = Checks.all("2026-11-02", Seq(day("2026-11-01"), day("2026-11-02", mean = 2000), day("2026-11-03", mean = 2000)))
    assert(c.find(_.name == "mean_amount").get.status == "CRITICAL")   // only 11-01 is history
  }

  test("incident 1: the file is corrected and re-run, but silver still holds cents: silver_vs_bronze is CRITICAL") {
    val c = Checks.silverAgrees(day("2026-11-04", mean = 1251.16, silver = 124885.57), Slo())
    assert(c.status == "CRITICAL"); assert(c.detail.startsWith("+9881.6%"))
  }
  test("silver_vs_bronze: no silver rows from a day with valid rows is CRITICAL") {
    assert(!Checks.silverAgrees(DayProfile("d", 10, 10, 0, 5.0, 1, None), Slo()).ok)
  }
}
