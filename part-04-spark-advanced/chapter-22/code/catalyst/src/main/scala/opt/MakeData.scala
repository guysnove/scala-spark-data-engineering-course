package opt

import org.apache.spark.sql.functions._

/** Synthetic data (no real people): 3,000,000 claims, 2,000 providers, 50,000 members, plus a copy of the claims
  * sorted by service date with small Parquet row groups, so min/max statistics can skip data. Deterministic. */
object MakeData {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("make-data")
    val pick = (xs: Seq[String], salt: Int) => element_at(array(xs.map(lit): _*), (pmod(hash(col("id"), lit(salt)), lit(xs.size)) + 1).cast("int"))
    val claims = spark.range(0, 3000000, 1, 12).select(
      format_string("C%08d", col("id")).as("claim_id"),
      format_string("M%06d", pmod(hash(col("id"), lit(13)), lit(50000)) + 1).as("member_id"),
      format_string("P%05d", pmod(hash(col("id"), lit(11)), lit(2000)) + 1).as("provider_id"),
      date_add(lit("2025-01-01").cast("date"), pmod(hash(col("id"), lit(3)), lit(669)).cast("int")).as("service_date"),
      (lit(20) + pmod(hash(col("id"), lit(5)), lit(200000)) / 100.0).cast("decimal(10,2)").as("amount"),
      pick(Seq("Cardiology", "Oncology", "Orthopedics", "Primary care", "Imaging", "Pharmacy"), 17).as("category"),
      pick(Seq("SUBMITTED", "PAID", "PAID", "PAID", "DENIED", "ADJUSTED"), 19).as("status"),
      format_string("D%03d", pmod(hash(col("id"), lit(23)), lit(400))).as("diagnosis_code"),
      concat(lit("note "), sha2(col("id").cast("string"), 256)).as("notes"))               // a wide text column nobody needs
    claims.write.mode("overwrite").parquet(Common.claims)
    claims.orderBy("service_date").coalesce(4).write.mode("overwrite")
      .option("parquet.block.size", 1024 * 1024).parquet(Common.sorted)                       // ~1 MB row groups, sorted by date
    spark.range(1, 2001).select(format_string("P%05d", col("id")).as("provider_id"), format_string("Provider %d", col("id")).as("name"),
      element_at(array(Seq("North", "South", "East", "West", "Coast", "Valley").map(lit): _*), (pmod(col("id"), lit(6)) + 1).cast("int")).as("region"),
      when(col("id") % 4 === 0, lit("OUT")).otherwise(lit("IN")).as("network"))
      .coalesce(1).write.mode("overwrite").parquet(Common.providers)
    spark.range(1, 50001).select(format_string("M%06d", col("id")).as("member_id"),
      element_at(array(lit("BRONZE"), lit("SILVER"), lit("GOLD")), (pmod(col("id"), lit(3)) + 1).cast("int")).as("plan"),
      (lit(1940) + pmod(col("id"), lit(70))).as("birth_year"))
      .coalesce(1).write.mode("overwrite").parquet(Common.members)
    for (p <- Seq(Common.claims, Common.sorted, Common.providers, Common.members))
      println(f"$p%-20s ${spark.read.parquet(p).count()}%,10d rows  ${Common.mb(new java.io.File(p).listFiles().filter(_.getName.startsWith("part-")).map(_.length).sum)}")
    spark.stop()
  }
}
