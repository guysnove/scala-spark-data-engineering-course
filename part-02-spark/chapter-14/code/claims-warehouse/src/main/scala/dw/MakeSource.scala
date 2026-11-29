package dw

import org.apache.spark.sql.functions._
import org.apache.spark.sql.{Column, DataFrame, SaveMode}

/** Synthetic healthcare-claims source data, as an operational claims system would export it (CSV).
  * No real people, providers or codes: "Member 17", "Clinic 12", diagnosis "DX-RES-03", procedure "PR-017".
  *   data/source/  members, member_changes, providers, provider_updates, diagnoses, procedures, claims, claim_lines
  *   data/extract/ a flat, denormalised extract of 2,000 claim lines (for the normalisation lesson) */
object MakeSource {
  def r(seed: Int, n: Int, c: Column = col("id")): Column = pmod(hash(c, lit(seed)), lit(n))
  def pick(seed: Int, xs: Seq[String], c: Column = col("id")): Column = element_at(array(xs.map(lit): _*), (r(seed, xs.size, c) + 1).cast("int"))
  def csv(df: DataFrame, name: String): Unit = df.coalesce(1).write.mode(SaveMode.Overwrite).option("header", "true").csv(s"data/source/$name")

  def main(args: Array[String]): Unit = {
    val spark = Common.session("make-source")
    val regions = Seq("North", "South", "East", "West", "Central", "Coast", "Valley", "Highlands")
    // members: 8,000; plan and region as of 1 Jan 2025
    val members = spark.range(1, 8001).select(format_string("M%05d", col("id")).as("member_id"), concat(lit("Member "), col("id")).as("name"),
      (lit(1940) + r(1, 66)).cast("int").as("birth_year"), pick(2, regions).as("region"),
      pick(3, Seq("BRONZE", "BRONZE", "SILVER", "SILVER", "SILVER", "GOLD")).as("plan"), lit("2025-01-01").cast("date").as("enrolled_from"))
    // changes: ~1 in 5 members changes plan once, ~1 in 10 moves region once, on a date in 2025-26 (type 2 history)
    val changes = spark.range(1, 8001).filter(r(4, 5) === 0 || r(5, 10) === 0).select(format_string("M%05d", col("id")).as("member_id"),
      date_add(lit("2025-03-01").cast("date"), r(6, 600).cast("int")).as("effective_date"),
      when(r(4, 5) === 0, pick(7, Seq("BRONZE", "SILVER", "GOLD"))).as("new_plan"), when(r(5, 10) === 0, pick(8, regions)).as("new_region"))
    // providers: 400 clinics; a few name typos corrected later (type 1); some change network status (type 2)
    val specialties = Seq("General practice", "Cardiology", "Orthopaedics", "Dermatology", "Paediatrics", "Radiology", "Physiotherapy", "Pharmacy")
    val providers = spark.range(1, 401).select(format_string("P%04d", col("id")).as("provider_id"),
      when(col("id") % 50 === 7, concat(lit("Clinc "), col("id"))).otherwise(concat(lit("Clinic "), col("id"))).as("name"),     // typo: "Clinc"
      pick(9, specialties).as("specialty"), when(r(10, 4) === 0, "OUT").otherwise("IN").as("network"))
    val providerUpdates = providers.filter(col("name").startsWith("Clinc")).select(col("provider_id"), regexp_replace(col("name"), "Clinc", "Clinic").as("name"), lit(null).cast("string").as("network"), lit("2026-02-01").cast("date").as("effective_date"))
      .unionByName(spark.range(1, 401).filter(col("id") % 25 === 3).select(format_string("P%04d", col("id")).as("provider_id"), lit(null).cast("string").as("name"), lit("IN").as("network"), lit("2026-01-01").cast("date").as("effective_date")))
    // reference data: diagnosis and procedure codes (made up)
    val cats = Seq(("RES", "Respiratory"), ("CAR", "Cardiovascular"), ("MSK", "Musculoskeletal"), ("SKN", "Skin"), ("MET", "Metabolic"), ("INJ", "Injury"), ("PRE", "Preventive"), ("OTH", "Other"))
    import spark.implicits._
    val diagnoses = cats.flatMap { case (c, n) => (1 to 5).map(i => (f"DX-$c-$i%02d", s"$n condition $i", n)) }.toDF("diagnosis_code", "description", "category")
    val pcats = Seq("Consultation", "Imaging", "Laboratory", "Therapy", "Surgery", "Medication")
    val procedures = spark.range(1, 61).select(format_string("PR-%03d", col("id")).as("procedure_code"), concat(lit("Procedure "), col("id")).as("description"),
      element_at(array(pcats.map(lit): _*), ((col("id") - 1) % 6 + 1).cast("int")).as("category"), round(lit(25) + r(11, 47500) / 100.0, 2).cast("decimal(10,2)").as("standard_price"))
    // claims: 300,000 over Jan 2025 - Oct 2026; 1-5 lines each
    val claims = spark.range(1, 300001).select(format_string("C%07d", col("id")).as("claim_id"), format_string("M%05d", r(12, 8000) + 1).as("member_id"),
      format_string("P%04d", r(13, 400) + 1).as("provider_id"), date_add(lit("2025-01-01").cast("date"), r(14, 669).cast("int")).as("service_date"),
      element_at(array(diagnoses.collect().toSeq.map(rw => lit(rw.getString(0))): _*), (r(15, 40) + 1).cast("int")).as("diagnosis_code"), col("id"))
      .withColumn("submitted_date", date_add(col("service_date"), (r(16, 20) + 1).cast("int")))
      .withColumn("status", when(r(17, 20) === 0, "DENIED").when(col("service_date") > lit("2026-10-10").cast("date"), "PENDING").otherwise("PAID"))
      .withColumn("adjudicated_date", when(col("status") =!= "PENDING", date_add(col("submitted_date"), (r(18, 25) + 2).cast("int"))))
      .withColumn("paid_date", when(col("status") === "PAID", date_add(col("adjudicated_date"), (r(19, 15) + 1).cast("int"))))
    val lines = claims.select(col("claim_id"), col("status"), col("id"), explode(sequence(lit(1), (r(20, 5) + 1).cast("int"))).as("line_no"))
      .withColumn("procedure_code", format_string("PR-%03d", pmod(hash(col("id"), col("line_no")), lit(60)) + 1))
      .join(procedures.select("procedure_code", "standard_price"), "procedure_code")
      .withColumn("units", (pmod(hash(col("line_no"), col("id")), lit(3)) + 1).cast("int"))
      .withColumn("billed", (col("standard_price") * col("units") * 1.3).cast("decimal(12,2)"))
      .withColumn("allowed", (col("standard_price") * col("units")).cast("decimal(12,2)"))
      .withColumn("paid", when(col("status") === "PAID", (col("allowed") * 0.8).cast("decimal(12,2)")).otherwise(lit(0).cast("decimal(12,2)")))
      .select("claim_id", "line_no", "procedure_code", "units", "billed", "allowed", "paid")
    csv(members, "members"); csv(changes, "member_changes"); csv(providers, "providers"); csv(providerUpdates, "provider_updates")
    csv(diagnoses, "diagnoses"); csv(procedures, "procedures"); csv(claims.drop("id"), "claims"); csv(lines, "claim_lines")

    // a flat extract: claim lines with member, provider and diagnosis copied onto every line; one line has its member's region typed differently
    val s = (n: String) => spark.read.option("header", "true").option("inferSchema", "true").csv(s"data/source/$n")
    val flat = s("claim_lines").join(s("claims"), "claim_id").filter(col("claim_id") <= "C0000700")
      .join(s("members").select("member_id", "name", "region", "plan"), "member_id").join(s("providers").withColumnRenamed("name", "provider_name"), "provider_id")
      .join(s("diagnoses").withColumnRenamed("description", "diagnosis").withColumnRenamed("category", "diagnosis_category"), "diagnosis_code")
      .select("claim_id", "line_no", "service_date", "member_id", "name", "region", "plan", "provider_id", "provider_name", "specialty", "diagnosis_code", "diagnosis", "diagnosis_category", "procedure_code", "units", "paid")
      .withColumn("region", when(col("claim_id") === "C0000002" && col("line_no") === 2, lower(col("region"))).otherwise(col("region")))
    flat.coalesce(1).write.mode(SaveMode.Overwrite).option("header", "true").csv("data/extract")

    println("source: " + Seq("members", "member_changes", "providers", "provider_updates", "diagnoses", "procedures", "claims", "claim_lines").map(t => f"$t ${s(t).count()}%,d").mkString(", "))
    println(f"extract: ${spark.read.option("header", "true").csv("data/extract").count()}%,d flat rows")
    spark.stop()
  }
}
