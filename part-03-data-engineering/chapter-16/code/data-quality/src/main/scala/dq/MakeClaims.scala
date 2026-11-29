package dq

import org.apache.spark.sql.functions._
import org.apache.spark.sql.{Column, SaveMode}

/** Synthetic healthcare claims (no real people, providers or codes) in three daily batches, with quality problems planted on purpose.
  *   data/reference/   members (5,000), providers (300), diagnosis codes (40)
  *   data/incoming/claims_2026-11-0N.json   batch 1: a few problems · batch 2: many more · batch 3: the producer changed the schema */
object MakeClaims {
  def r(seed: Int, n: Int): Column = pmod(hash(col("id"), lit(seed)), lit(n))
  def main(args: Array[String]): Unit = {
    val spark = Common.session("make-claims", delta = false)
    import spark.implicits._
    spark.range(1, 5001).select(format_string("M%05d", col("id")).as("member_id"), (lit(1940) + r(1, 66)).cast("int").as("birth_year"),
      when(r(2, 10) === 0, lit("2026-12-31")).otherwise(lit("2027-12-31")).cast("date").as("coverage_end"))
      .coalesce(1).write.mode(SaveMode.Overwrite).parquet("data/reference/members")
    spark.range(1, 301).select(format_string("P%04d", col("id")).as("provider_id"), element_at(array(Seq("GP", "Cardiology", "Orthopaedics", "Radiology").map(lit): _*), (r(3, 4) + 1).cast("int")).as("specialty"))
      .coalesce(1).write.mode(SaveMode.Overwrite).parquet("data/reference/providers")
    val cats = Seq("RES", "CAR", "MSK", "SKN", "MET", "INJ", "PRE", "OTH")
    cats.flatMap(c => (1 to 5).map(i => (f"DX-$c-$i%02d", c))).toDF("diagnosis_code", "category").coalesce(1).write.mode(SaveMode.Overwrite).parquet("data/reference/diagnoses")

    def batch(day: Int, n: Int, bad: Double) = {
      val p = (k: Int) => r(100 + k, 10000) < (bad * 10000).toInt          // "this row gets problem k" with probability `bad`
      spark.range(day * 100000L, day * 100000L + n).select(
        format_string("CL%07d", col("id")).as("claim_id"),
        when(p(1), lit(null)).otherwise(format_string("M%05d", r(4, 5000) + 1)).as("member_id"),                            // completeness
        when(p(2), lit("P9999")).otherwise(format_string("P%04d", r(5, 300) + 1)).as("provider_id"),                        // referential integrity
        date_sub(lit(s"2026-11-0$day").cast("date"), (r(6, 20) + 1).cast("int")).as("svc"),
        when(p(3), lit("DX-XX-99")).when(p(4), lit("dx res 1")).otherwise(format_string("DX-%s-%02d",
          element_at(array(cats.map(lit): _*), (r(7, 8) + 1).cast("int")), r(8, 5) + 1)).as("diagnosis_code"),              // validity
        round(lit(20) + r(9, 200000) / 100.0, 2).as("billed"),
        when(p(5), lit("PAYED")).otherwise(element_at(array(lit("PAID"), lit("PAID"), lit("PAID"), lit("DENIED"), lit("PENDING")), (r(10, 5) + 1).cast("int"))).as("status"),
        col("id"))
        .withColumn("service_date", when(p(6), date_add(lit(s"2026-11-0$day").cast("date"), 30)).otherwise(col("svc")))      // future dates
        .withColumn("received_at", (col("svc").cast("timestamp") + expr("INTERVAL 2 DAYS")).cast("string"))
        .withColumn("received_at", when(p(7), (col("svc").cast("timestamp") - expr("INTERVAL 3 DAYS")).cast("string")).otherwise(col("received_at")))  // consistency
        .withColumn("allowed", round(col("billed") * 0.8, 2))
        .withColumn("paid", when(col("status") === "PAID", when(p(8), col("allowed") * 1.5).otherwise(col("allowed") * 0.9)).otherwise(lit(0.0)))  // accuracy: paid > allowed
        .withColumn("paid", round(col("paid"), 2))
        .select("claim_id", "member_id", "provider_id", "service_date", "received_at", "diagnosis_code", "billed", "allowed", "paid", "status", "id")
    }
    def dupes(df: org.apache.spark.sql.DataFrame, k: Int) = df.unionByName(df.filter(pmod(hash(col("id"), lit(99)), lit(1000)) < k))   // exact duplicates
    val b1 = dupes(batch(1, 20000, 0.002), 2).drop("id")
    val b2base = batch(2, 20000, 0.02)
    val resent = b2base.filter(pmod(hash(col("id"), lit(77)), lit(400)) === 0).withColumn("claim_id", format_string("CL09%05d", col("id") % 100000))   // the same claims, re-sent under new ids
    val b2 = dupes(b2base, 15).unionByName(resent).drop("id")
    val b3 = batch(3, 20000, 0.002).drop("id").withColumnRenamed("member_id", "patient_id").withColumn("billed", format_string("%.2f EUR", col("billed")))  // breaking change
    for ((d, df) <- Seq(1 -> b1, 2 -> b2, 3 -> b3)) df.coalesce(1).write.mode(SaveMode.Overwrite).json(s"data/incoming/claims_2026-11-0$d")
    println(s"reference: members 5,000, providers 300, diagnosis codes 40")
    println(Seq(1, 2, 3).map(d => f"batch 2026-11-0$d: ${spark.read.json(s"data/incoming/claims_2026-11-0$d").count()}%,d claims").mkString("; "))
    spark.stop()
  }
}
