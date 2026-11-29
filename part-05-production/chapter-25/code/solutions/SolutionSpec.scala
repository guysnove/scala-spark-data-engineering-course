package pipe

import org.apache.spark.sql.functions._

/** Exercise 1 (solution): the new rule, written test-first. These tests failed before the rule was added. */
class AmountLimitSpec extends SparkTestSuite {
  def issues(amount: String) = Transform.validate(Transform.parse(rawRows(Seq("C1", "1", "M1", "2026-10-03", amount, "PAID", "2026-11-01 08:00:00"))), "2026-11-02")
    .select("issues").first().getSeq[String](0)

  test("an amount over 100,000.00 is quarantined") { assert(issues("100000.01") == Seq("amount over limit")) }
  test("exactly 100,000.00 is allowed (the boundary)") { assert(issues("100000.00").isEmpty) }
  test("a negative amount still gets only the old issue") { assert(issues("-1") == Seq("bad amount")) }
  test("an amount too big for DECIMAL(12,2) is 'bad amount', not a crash") { assert(issues("99999999999.00") == Seq("bad amount")) }
}

/** Exercise 2 (solution): properties of gold, checked on generated silver data (fixed seeds). */
class GoldPropertySpec extends SparkTestSuite {
  def silver(seed: Int) = {
    val r = new scala.util.Random(seed)
    val rows = (1 to 60).map(i => Seq(f"C$i%03d", "1", s"M${r.nextInt(5)}", f"2026-${9 + r.nextInt(3)}%02d-1${r.nextInt(9)}",
      s"${r.nextInt(100000) / 100.0}", Schemas.statuses(r.nextInt(4)), "2026-11-01 08:00:00"))
    Transform.toSilver(Transform.parse(rawRows(rows: _*)))
  }
  for (seed <- 1 to 6) test(s"gold adds up to silver, seed $seed") {
    val s = silver(seed); val g = Transform.gold(s)
    assert(g.agg(sum("claims")).first().getLong(0) == s.count(), "every claim counted once")
    val paidGold = Option(g.agg(sum("paid")).first().getDecimal(0)).map(BigDecimal(_)).getOrElse(BigDecimal(0))
    val paidSilver = Option(s.filter(col("status") === "PAID").agg(sum("amount")).first().getDecimal(0)).map(BigDecimal(_)).getOrElse(BigDecimal(0))
    assert(paidGold == paidSilver, "paid totals match")
    assert(g.groupBy("member_id", "month").count().filter(col("count") > 1).isEmpty, "one row per member and month")
  }
}
