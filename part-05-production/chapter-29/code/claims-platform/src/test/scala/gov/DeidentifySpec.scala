package gov

import cloud.SparkTestSuite
import org.apache.spark.sql.functions.col

class DeidentifySpec extends SparkTestSuite {
  test("paid bands, including members with no paid claims") {
    import spark.implicits._
    val df = Seq[Option[BigDecimal]](None, Some(BigDecimal(999.99)), Some(BigDecimal(1000)), Some(BigDecimal(25000))).toDF("paid")
    assert(df.select(Deidentify.bands(col("paid"))).as[String].collect().toSeq == Seq("no paid claims", "under 1k", "1k-5k", "20k+"))
  }
}
