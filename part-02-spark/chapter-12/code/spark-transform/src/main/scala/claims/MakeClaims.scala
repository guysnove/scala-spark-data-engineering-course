package claims

import org.apache.spark.sql.functions._

/** SYNTHETIC claims-like data: no real people, no real codes of any person. Two source systems that disagree on format,
  * several versions per claim, exact duplicates, and a few invalid records. */
object MakeClaims {
  def main(args: Array[String]): Unit = {
    val n = args.headOption.map(_.toLong).getOrElse(600000L)          // number of distinct claims
    val spark = Common.session("make-claims")
    val plans = array(lit("BRONZE"), lit("SILVER"), lit("GOLD"))
    val regions = array(lit("North"), lit("South"), lit("East"), lit("West"))
    spark.range(1, 5001).select(format_string("M%06d", col("id")).as("member_id"),
        element_at(plans, (col("id") % 3 + 1).cast("int")).as("plan"), element_at(regions, (col("id") % 4 + 1).cast("int")).as("region"))
      .write.mode("overwrite").parquet("data/members")
    val specs = array(lit("General practice"), lit("Cardiology"), lit("Radiology"), lit("Pharmacy"), lit("Physiotherapy"))
    spark.range(1, 301).select(format_string("P%04d", col("id")).as("provider_id"), concat(lit("Provider "), col("id")).as("name"),
        element_at(specs, (col("id") % 5 + 1).cast("int")).as("specialty"), when(col("id") % 7 === 0, "OUT").otherwise("IN").as("network"))
      .coalesce(1).write.mode("overwrite").option("header", "true").csv("data/providers")

    // One row per claim VERSION: claims have 1, 2 or 3 versions (an original and adjustments)
    val diag = array(lit("E11.9"), lit("I10"), lit("J45.909"), lit("M54.5"), lit("Z00.00"), lit("K21.9"))
    val versions = spark.range(1, n + 1).withColumn("versions", (col("id") % 3 + 1).cast("int"))
      .withColumn("version", explode(sequence(lit(1), col("versions"))))
      .select(
        format_string("C%08d", col("id")).as("claim_id"), col("version"),
        // claim 13, 26, ... has no member; every 10,007th points to a member that doesn't exist
        when(col("id") % 13 === 0 && col("version") === 1, lit(null))
          .when(col("id") % 10007 === 0, lit("M999999"))
          .otherwise(format_string("M%06d", col("id") * 7 % 5000 + 1)).as("member_id"),
        format_string("P%04d", col("id") * 11 % 300 + 1).as("provider_id"),
        date_add(lit("2026-01-01"), (col("id") * 17 % 300).cast("int")).as("service_date"),
        // amounts change between versions; version 2 of every 97th claim is negative (invalid)
        when(col("id") % 97 === 0 && col("version") === 2, lit(-1.0) * (col("id") % 500 + 20))
          .otherwise(round((col("id") * 7919 % 50000) / 100.0 + 15 + col("version") * 2.5, 2)).as("amount"),
        element_at(array(lit("SUBMITTED"), lit("ADJUDICATED"), lit("PAID")), col("version")).as("status0"),
        slice(diag, (col("id") % 4 + 1).cast("int"), (col("id") % 3 + 1).cast("int")).as("diagnoses"),
        (unix_timestamp(lit("2026-01-01 08:00:00")) + col("id") * 37 % 25000000 + col("version") * 86400 * 3).as("updated_epoch"))
      .withColumn("status", when(col("claim_id").endsWith("5") && col("version") === 3, "VOID").otherwise(col("status0"))).drop("status0")
      .withColumn("updated_at", timestamp_seconds(col("updated_epoch"))).drop("updated_epoch")

    // System A: claims whose number is odd, plus every 4th even one (overlap with B). CSV, messy text.
    val a = versions.filter(substring(col("claim_id"), 9, 1).cast("int") % 2 === 1 || substring(col("claim_id"), 8, 2).cast("int") % 4 === 0)
    a.select(col("claim_id"), col("version"), col("member_id"), col("provider_id"),
        date_format(col("service_date"), "yyyy-MM-dd").as("service_date"),
        concat(lit("$"), format_number(col("amount"), 2)).as("billed"),                          // text: "$1,234.50"
        when(col("version") === 1, lower(col("status"))).otherwise(initcap(col("status"))).as("status"),  // inconsistent case
        concat_ws(";", col("diagnoses")).as("diagnosis_codes"),
        date_format(col("updated_at"), "yyyy-MM-dd HH:mm:ss").as("updated_at"))
      .union(a.filter(col("claim_id").endsWith("11") && col("version") === 1)                       // exact duplicates: sent twice
        .select(col("claim_id"), col("version"), col("member_id"), col("provider_id"), date_format(col("service_date"), "yyyy-MM-dd"),
          concat(lit("$"), format_number(col("amount"), 2)), lower(col("status")), concat_ws(";", col("diagnoses")), date_format(col("updated_at"), "yyyy-MM-dd HH:mm:ss")))
      .write.mode("overwrite").option("header", "true").csv("data/claims_a")

    // System B: claims whose number is even. JSON, other names, other date format, arrays, an unparseable date now and then.
    val b = versions.filter(substring(col("claim_id"), 9, 1).cast("int") % 2 === 0)
    b.select(col("claim_id").as("claimId"), col("version").as("ver"), col("member_id").as("memberId"), col("provider_id").as("providerId"),
        when(col("claim_id").endsWith("0006"), lit("31/02/2026")).otherwise(date_format(col("service_date"), "MM/dd/yyyy")).as("serviceDate"),
        col("amount"), col("status"), col("diagnoses"), date_format(col("updated_at"), "yyyy-MM-dd'T'HH:mm:ss'Z'").as("lastUpdate"))
      .write.mode("overwrite").json("data/claims_b")

    println(f"members 5,000, providers 300, claims $n%,d with ${versions.count()}%,d versions (SYNTHETIC)")
    spark.stop()
  }
}
