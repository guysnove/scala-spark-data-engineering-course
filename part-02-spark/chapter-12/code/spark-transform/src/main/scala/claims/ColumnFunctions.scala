package claims

import org.apache.spark.sql.functions._

/** Column transformations: strings, dates and timestamps, casting, and conditional expressions. */
object ColumnFunctions {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("column-functions")
    val a = spark.read.option("header", "true").csv("data/claims_a")       // all columns are strings: exactly as in the file
      .filter(col("claim_id").isin("C00000001", "C00000097", "C00000013", "C00002011"))
    a.show(truncate = false)

    // Strings
    a.select(col("claim_id"),
        substring(col("claim_id"), 2, 8).cast("int").as("claim_no"),              // "C00000097" -> 97
        upper(col("status")).as("status"), initcap(col("status")).as("initcap"),
        regexp_replace(col("billed"), "[$,]", "").as("billed_digits"),
        split(col("diagnosis_codes"), ";").as("codes"),
        concat_ws("-", col("member_id"), col("provider_id")).as("member_provider"),
        lpad(col("version"), 3, "0").as("v"))
      .show(truncate = false)

    // Dates and timestamps
    a.select(col("claim_id"), to_date(col("service_date"), "yyyy-MM-dd").as("service_date"))
      .withColumn("year", year(col("service_date"))).withColumn("month", month(col("service_date")))
      .withColumn("weekday", date_format(col("service_date"), "EEE"))
      .withColumn("month_start", trunc(col("service_date"), "month"))
      .withColumn("plus_30d", date_add(col("service_date"), 30))
      .withColumn("days_to_xmas", datediff(lit("2026-12-25").cast("date"), col("service_date")))
      .show()
    a.select(col("claim_id"), to_timestamp(col("updated_at")).as("ts"))
      .withColumn("hour", hour(col("ts"))).withColumn("hour_bucket", date_trunc("hour", col("ts")))
      .withColumn("epoch", unix_timestamp(col("ts"))).show(truncate = false)

    // Casting: cast returns null on bad input (ANSI off) or fails (ANSI on); try_cast always returns null
    println(s"spark.sql.ansi.enabled = ${spark.conf.get("spark.sql.ansi.enabled")}")
    val raw = spark.sql("SELECT * FROM VALUES ('42'), ('4.2'), ('$7'), ('x') AS t(s)")
    raw.select(col("s"), expr("try_cast(s AS INT)").as("try_int"), expr("try_cast(s AS DECIMAL(5,2))").as("try_dec")).show()
    try raw.select(col("s").cast("int")).collect()
    catch { case e: Exception => println(s"cast(s AS INT) with ANSI on: ${e.getClass.getSimpleName}: ${e.getMessage.split("\n").head.take(90)}") }

    // Conditional expressions
    a.select(col("claim_id"), col("billed"),
        when(col("member_id").isNull, "no member").when(col("billed").startsWith("$-"), "negative").otherwise("ok").as("check"),
        coalesce(col("member_id"), lit("UNKNOWN")).as("member"),
        expr("CASE WHEN version = '1' THEN 'original' ELSE 'adjustment' END").as("kind"))
      .show()
    spark.stop()
  }
}
