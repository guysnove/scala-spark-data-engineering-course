package solutions

import cloud.{Schemas, SparkTestSuite}
import platform.{Arrived, FileDecision, Ingest}

class CapstoneSolutionsSpec extends SparkTestSuite {
  import spark.implicits._
  test("A: a pipe-delimited TPA file is recognised, validated and read into the bronze shape") {
    val s = TpaSource.tpa; assert(s.dayOf("tpa_2026-11-08.psv").contains("2026-11-08"))
    val d = tempDir("tpa"); val p = java.nio.file.Paths.get(d, "tpa_2026-11-08.psv")
    java.nio.file.Files.write(p, (Schemas.raw.fieldNames.mkString("|") + "\nC7|1|M00007|2026-10-03|55.10|PAID|2026-11-08 08:00:00\n").getBytes)
    assert(TpaSource.validateHeader(Schemas.raw.fieldNames.mkString("|"), s, Schemas.raw.fieldNames.toSeq))
    val df = Ingest.read(spark, FileDecision(Arrived("file:" + p, "tpa_2026-11-08.psv", 0, 0, s, "2026-11-08"), "h", "LOADED", ""))
    assert(df.select("claim_id", "amount", "source_system").as[(String, String, String)].collect().toSeq == Seq(("C7", "55.10", "tpa")))
  }
  test("B: day 6's real numbers pass (19.8% late); a held-back batch fails") {
    val ok = LateCheck(59888, 302003); assert(ok.ok, ok.toString); info(s"day 6: ${ok.observed} (${ok.detail})")
    assert(LateCheck(120000, 300000).status == "WARNING")
  }
  test("C: M00032 was on MEDICAID on 1 November and on MEDICARE_ADVANTAGE on 8 November (the real SCD2 rows)") {
    val plans = Seq(("M00032", "MEDICAID", "2026-01-01", "2026-11-06"), ("M00032", "MEDICARE_ADVANTAGE", "2026-11-07", "9999-12-31"))
      .toDF("member_id", "plan", "valid_from", "valid_to").withColumn("valid_from", $"valid_from".cast("date")).withColumn("valid_to", $"valid_to".cast("date"))
    assert(PlanOn(plans, "M00032", "2026-11-01").contains("MEDICAID")); assert(PlanOn(plans, "M00032", "2026-11-08").contains("MEDICARE_ADVANTAGE"))
    assert(PlanOn(plans, "M99999", "2026-11-08").isEmpty)
  }
}
