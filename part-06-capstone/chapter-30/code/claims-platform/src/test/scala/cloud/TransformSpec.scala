package cloud

import org.apache.spark.sql.functions._

/** Unit tests: one transformation, tiny inputs written in the test, exact expected outputs. */
class ParseSpec extends SparkTestSuite {
  import spark.implicits._

  test("parse trims, upper-cases and types every column") {
    val p = Transform.parse(rawRows(Seq(" c1 ", "2", " m01", "2026-10-03", "120.50", "paid", "2026-11-01 08:00:00")))
    val r = p.first()
    assert(r.getAs[String]("claim_id") == "C1" && r.getAs[Int]("version") == 2 && r.getAs[String]("member_id") == "M01")
    assert(r.getAs[java.sql.Date]("service_date").toString == "2026-10-03")
    assert(r.getAs[java.math.BigDecimal]("amount") == new java.math.BigDecimal("120.50"))
    assert(r.getAs[String]("status") == "PAID")
  }

  test("amounts with thousands separators and currency signs are parsed") {
    val p = Transform.parse(rawRows(Seq("C1", "1", "M1", "2026-10-03", "1,250.50"), Seq("C2", "1", "M1", "2026-10-03", "$99")))
    assert(p.select("amount").as[java.math.BigDecimal].collect().map(_.toPlainString).sorted.toSeq == Seq("1250.50", "99.00"))
  }

  test("unparseable values become null instead of failing the job") {
    val p = Transform.parse(rawRows(Seq("C1", "two", "M1", "2026-13-01", "n/a", "PAID", "yesterday")))
    val r = p.first()
    assert(r.isNullAt(r.fieldIndex("version")) && r.isNullAt(r.fieldIndex("service_date")) && r.isNullAt(r.fieldIndex("amount")) && r.isNullAt(r.fieldIndex("updated_at")))
  }

  test("null and empty inputs stay null (null handling)") {
    val p = Transform.parse(rawRows(Seq(null, null, "", null, null, null, null)))
    val r = p.first()
    assert(r.isNullAt(0) && r.getAs[String]("member_id") == "")
  }
}

class ValidateSpec extends SparkTestSuite {
  def issues(row: Seq[String]): Seq[String] =
    Transform.validate(Transform.parse(rawRows(row)), "2026-11-02").select("issues").first().getSeq[String](0)
  val ok = Seq("C1", "1", "M1", "2026-10-03", "10.00", "PAID", "2026-11-01 08:00:00")

  test("a valid row has no issues") { assert(issues(ok).isEmpty) }
  test("negative amount is rejected; zero is allowed (a denied claim)") {
    assert(issues(ok.updated(4, "-5")) == Seq("bad amount")); assert(issues(ok.updated(4, "0")).isEmpty)
  }
  test("missing member: null and empty both count") {
    assert(issues(ok.updated(2, null)) == Seq("missing member")); assert(issues(ok.updated(2, "  ")) == Seq("missing member"))
  }
  test("impossible and future dates are different problems") {
    assert(issues(ok.updated(3, "2026-13-01")) == Seq("bad service_date"))
    assert(issues(ok.updated(3, "2026-12-25")) == Seq("future service_date"))
  }
  test("unknown status, including null") {
    assert(issues(ok.updated(5, "ON HOLD")) == Seq("unknown status")); assert(issues(ok.updated(5, null)) == Seq("unknown status"))
  }
  test("a row can break several rules at once, and all are reported") {
    assert(issues(Seq("C1", "0", null, "x", "-1", "?", "2026-11-01 08:00:00")).toSet ==
      Set("bad version", "missing member", "bad service_date", "bad amount", "unknown status"))
  }
}

class LatestSpec extends SparkTestSuite {
  def latestOf(rows: Seq[String]*) = Transform.latest(Transform.parse(rawRows(rows: _*)))
  val base = Seq("C1", "1", "M1", "2026-10-03", "10.00", "SUBMITTED", "2026-11-01 08:00:00")

  test("the highest version wins") {
    val r = latestOf(base, base.updated(1, "3").updated(5, "PAID"), base.updated(1, "2")).first()
    assert(r.getAs[Int]("version") == 3 && r.getAs[String]("status") == "PAID")
  }
  test("exact duplicates collapse to one row") { assert(latestOf(base, base, base).count() == 1) }
  test("BUG-17: same version twice - the later update wins, every time") {
    val later = base.updated(5, "APPROVED").updated(6, "2026-11-01 09:00:00")
    for (_ <- 1 to 5) assert(latestOf(later, base).first().getAs[String]("status") == "APPROVED")
    for (_ <- 1 to 5) assert(latestOf(base, later).first().getAs[String]("status") == "APPROVED")
  }
  test("one row per claim, and other claims are untouched") {
    val df = latestOf(base, base.updated(0, "C2"), base.updated(0, "C2").updated(1, "2"))
    assert(df.count() == 2 && df.select("claim_id").distinct().count() == 2)
  }
}

class GoldSpec extends SparkTestSuite {
  test("claims are counted per member per month; only PAID counts towards paid") {
    val s = Transform.toSilver(Transform.parse(rawRows(
      Seq("C1", "1", "M1", "2026-10-03", "10.00", "PAID", "2026-11-01 08:00:00"),
      Seq("C2", "1", "M1", "2026-10-20", "5.00", "DENIED", "2026-11-01 08:00:00"),
      Seq("C3", "1", "M1", "2026-11-01", "7.00", "PAID", "2026-11-01 08:00:00"))))
    val g = Transform.gold(s).orderBy("month").collect().map(r => (r.getString(1), r.getLong(2), r.getDecimal(3).toPlainString)).toSeq
    assert(g == Seq(("2026-10", 2L, "10.00"), ("2026-11", 1L, "7.00")))
  }
  test("a member with only unpaid claims has paid = null, not 0") {
    val s = Transform.toSilver(Transform.parse(rawRows(Seq("C1", "1", "M9", "2026-10-03", "10.00", "DENIED", "2026-11-01 08:00:00"))))
    assert(Transform.gold(s).first().isNullAt(3))
  }
}
