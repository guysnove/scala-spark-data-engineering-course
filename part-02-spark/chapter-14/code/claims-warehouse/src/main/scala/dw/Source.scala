package dw

import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions.col

/** The operational source tables as temporary views: members, member_changes, providers, provider_updates, diagnoses, procedures, claims, claim_lines. */
object Source {
  val tables = Seq("members", "member_changes", "providers", "provider_updates", "diagnoses", "procedures", "claims", "claim_lines")
  val money = Set("billed", "allowed", "paid", "standard_price")
  /** CSV has no types: inferSchema guesses (money becomes a double), so money columns are cast to exact decimals. */
  def read(spark: SparkSession, t: String): DataFrame = {
    val df = spark.read.option("header", "true").option("inferSchema", "true").csv(s"data/source/$t")
    df.select(df.columns.toSeq.map(c => if (money(c)) col(c).cast("decimal(12,2)").as(c) else col(c)): _*)
  }
  def views(spark: SparkSession): Unit = tables.foreach(t => read(spark, t).createOrReplaceTempView(t))
}
