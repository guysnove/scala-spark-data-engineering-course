package obs

import cloud.SparkTestSuite

/** The monitor's profile: one row per day from the run log (latest run wins) and the raw rows' mean amount. */
class MonitorSpec extends SparkTestSuite {
  import spark.implicits._
  private def ts(s: String) = java.sql.Timestamp.valueOf(s)
  test("latest run per day; mean of readable, non-negative amounts; cents show up as a 100x mean") {
    val runLog = Seq(("2026-11-01", 4L, 3L, 1L, 900L, ts("2026-11-01 10:00:00")),
                     ("2026-11-02", 3L, 3L, 0L, 800L, ts("2026-11-02 10:00:00")),
                     ("2026-11-02", 3L, 2L, 1L, 700L, ts("2026-11-02 12:00:00")))      // re-run: this one counts
      .toDF("day", "read", "valid", "quarantined", "total_ms", "finished_at")
    val bronze = Seq(("2026-11-01", "10.00"), ("2026-11-01", "20.00"), ("2026-11-01", "-5"), ("2026-11-01", "n/a"),
                     ("2026-11-02", "1000"), ("2026-11-02", "2000"), ("2026-11-02", "\"3,000.00\""))
      .toDF("load_day", "amount").withColumn("load_day", $"load_day".cast("date"))
      .withColumn("amount", org.apache.spark.sql.functions.regexp_replace($"amount", "\"", ""))
    val silver = Seq(("claims_2026-11-01.csv", BigDecimal("10.00")), ("claims_2026-11-01.csv", BigDecimal("20.00")),
                     ("claims_2026-11-02.csv", BigDecimal("2000.00"))).toDF("source_file", "amount")
    val ps = Monitor.profiles(runLog, bronze, silver)
    assert(ps == Seq(DayProfile("2026-11-01", 4, 3, 1, 15.0, 900, Some(15.0)), DayProfile("2026-11-02", 3, 2, 1, 2000.0, 700, Some(2000.0))))
    assert(!Checks.amount(ps(1), ps.take(1), Slo()).ok)
  }
}
