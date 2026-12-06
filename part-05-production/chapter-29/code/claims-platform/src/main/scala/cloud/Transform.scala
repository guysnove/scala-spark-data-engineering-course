package cloud

import org.apache.spark.sql.{Column, DataFrame}
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._

/** The pipeline's logic, as small functions from DataFrame to DataFrame: no I/O, no SparkSession, easy to test. */
object Transform {
  /** Text to amount: "1,234.50" and "$12" are read; anything else becomes null. (Chapter 29: named, so the monitor uses the same rule.) */
  val AmountRule = "try_cast(regexp_replace(trim(amount), '[,$]', '') AS DECIMAL(12,2))"

  /** Text to types. Never throws: unparseable values become null, and validate() reports them. */
  def parse(raw: DataFrame): DataFrame = raw.select(
    upper(trim(col("claim_id"))).as("claim_id"),
    expr("try_cast(trim(version) AS INT)").as("version"),
    upper(trim(col("member_id"))).as("member_id"),
    expr("try_to_date(trim(service_date), 'yyyy-MM-dd')").as("service_date"),
    expr(AmountRule).as("amount"),
    upper(trim(col("status"))).as("status"),
    expr("try_to_timestamp(trim(updated_at))").as("updated_at"),
    col("source_file"))

  /** Business rules. Adds `issues`: an array of the rules each row breaks (empty = valid). */
  def validate(df: DataFrame, asOf: String): DataFrame = {
    def rule(name: String, broken: Column) = when(broken, lit(name))
    df.withColumn("issues", array_compact(array(
      rule("missing claim_id", col("claim_id").isNull || col("claim_id") === ""),
      rule("bad version", col("version").isNull || col("version") < 1),
      rule("missing member", col("member_id").isNull || col("member_id") === ""),
      rule("bad service_date", col("service_date").isNull),
      rule("future service_date", col("service_date") > lit(asOf).cast("date")),
      rule("bad amount", col("amount").isNull || col("amount") < 0),
      rule("unknown status", !coalesce(col("status").isin(Schemas.statuses: _*), lit(false))),
      rule("bad updated_at", col("updated_at").isNull))).cast("array<string>"))
  }

  /** One row per claim: the highest version; for the same version, the latest update; then the latest file.
    * A total order, so the result never depends on how Spark happens to partition the data. (BUG-17: ties.) */
  def latest(df: DataFrame): DataFrame = {
    val w = Window.partitionBy("claim_id").orderBy(col("version").desc, col("updated_at").desc, col("source_file").desc)
    df.withColumn("_rn", row_number().over(w)).filter(col("_rn") === 1).drop("_rn")
  }

  /** Gold: claims and paid amount per member per month (PAID claims count towards `paid`). */
  def gold(silver: DataFrame): DataFrame =
    silver.groupBy(col("member_id"), date_format(col("service_date"), "yyyy-MM").as("month"))
      .agg(count("*").as("claims"), sum(when(col("status") === "PAID", col("amount"))).as("paid"))

  /** The silver shape, in contract order. */
  def toSilver(df: DataFrame): DataFrame = df.select(Schemas.silver.fieldNames.toIndexedSeq.map(col): _*)

  /** For streaming input: the same rules, with duplicates (same claim, same version) dropped within a watermark. */
  def streamingSilver(parsed: DataFrame, asOf: String): DataFrame =
    validate(parsed, asOf).filter(size(col("issues")) === 0)
      .withWatermark("updated_at", "1 hour").dropDuplicatesWithinWatermark("claim_id", "version")
}
