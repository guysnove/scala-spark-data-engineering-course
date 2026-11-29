package solutions

import dq._
import org.apache.spark.sql.functions._

/** Independent B: duplicates that a key can't see: the same claim re-sent under a new claim_id. A dataset check with a threshold. */
object ProbableDuplicates {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("probable-duplicates", delta = false)
    for (day <- Seq("2026-11-01", "2026-11-02")) {
      val df = spark.read.option("primitivesAsString", "true").json(s"data/incoming/claims_$day").dropDuplicates()
      val groups = df.groupBy("member_id", "provider_id", "service_date", "diagnosis_code", "billed").agg(count(lit(1)).as("n"))
      val extra = groups.filter("n > 1").agg(coalesce(sum(col("n") - 1), lit(0L))).first().getLong(0)
      val rate = extra.toDouble / df.count()
      val check = Check("no_resent_claims", "uniqueness", "probable_duplicate_rate", None, None, Some(0.0), Some(0.001))
      println(f"$day: $extra%,d probable re-sent claims, rate $rate%.4f -> ${Validator.status(check, rate)}")
    }
    spark.stop()
  }
}
