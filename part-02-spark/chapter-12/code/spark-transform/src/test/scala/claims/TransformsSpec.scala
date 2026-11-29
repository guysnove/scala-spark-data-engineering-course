package claims

import org.apache.spark.sql.SparkSession
import org.scalatest.funsuite.AnyFunSuite
import java.sql.Timestamp

/** Reusable transformations are easy to test: tiny DataFrames in, expected rows out. */
class TransformsSpec extends AnyFunSuite {
  lazy val spark: SparkSession = { val s = SparkSession.builder().master("local[1]").appName("test").getOrCreate(); s.sparkContext.setLogLevel("ERROR"); s }
  import Transforms._

  test("money parses currency text and never throws") {
    import spark.implicits._
    val out = Seq("$1,234.50", "$-17.00", "n/a").toDF("billed").select(money("billed")).as[BigDecimal].collect().toSeq
    assert(out == Seq(BigDecimal("1234.50"), BigDecimal("-17.00"), null))
  }

  test("withValidation gives the first failing rule") {
    import spark.implicits._
    val df = Seq(("C1", null, Some(10.0), "2026-01-01"), ("C2", "M1", Some(-5.0), "2026-01-01"), ("C3", "M1", Some(5.0), "2026-01-01"))
      .toDF("claim_id", "member_id", "amount", "d").withColumn("service_date", $"d".cast("date"))
    val reasons = withValidation(df).orderBy("claim_id").select("invalid_reason").as[String].collect().toSeq
    assert(reasons == Seq("missing member", "bad amount", null))
  }

  test("latestValid keeps the newest valid version of each claim") {
    import spark.implicits._
    val t = (s: String) => Timestamp.valueOf(s"2026-01-0$s 00:00:00")
    val df = Seq(("C1", 1, t("1"), null), ("C1", 2, t("2"), null), ("C1", 3, t("3"), "bad amount"), ("C2", 1, t("1"), null))
      .toDF("claim_id", "version", "updated_at", "invalid_reason")
    val kept = latestValid(df).orderBy("claim_id").select("claim_id", "version").as[(String, Int)].collect().toSeq
    assert(kept == Seq(("C1", 2), ("C2", 1)))
  }
}
