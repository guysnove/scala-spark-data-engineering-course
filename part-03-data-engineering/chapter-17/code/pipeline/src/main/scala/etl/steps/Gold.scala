package etl.steps

import etl._
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._

/** Gold steps recompute only the event dates that silver changed in this batch (including late-arriving rows for
  * earlier dates), and replace exactly those partitions. */
abstract class GoldStep extends Step {
  def build(spark: SparkSession, silver: DataFrame, ctx: StepContext): DataFrame
  def run(spark: SparkSession, ctx: StepContext): StepResult = {
    val dates = Pipeline.affectedDates(spark, ctx.batchDate, "silver_dispensing")
    if (dates.isEmpty) return StepResult(0, 0, Nil, "nothing changed upstream: no dates to recompute")
    val silver = spark.table("silver.dispensing").filter(col("event_date").cast("string").isin(dates: _*) && col("status") === "OK")
    val out = build(spark, silver, ctx).withColumn("event_date", col("event_date").cast("string"))
      .withColumn("_run_id", lit(ctx.runId)).withColumn("_computed_at", current_timestamp())
    val n = Writers.replacePartitions(out, ctx.conf.target, "event_date", dates)
    StepResult(silver.count(), n, dates, s"recomputed ${dates.mkString(", ")}")
  }
}

class GoldDailyStoreSales extends GoldStep {
  def build(spark: SparkSession, silver: DataFrame, ctx: StepContext): DataFrame =
    silver.join(spark.table("silver.stores").select("store_id", "region"), Seq("store_id"), "left")
      .groupBy("event_date", "store_id", "region")
      .agg(count(lit(1)).as("transactions"), sum("quantity").as("items"), sum("amount").as("revenue"))
}

class GoldCategoryDaily extends GoldStep {
  def build(spark: SparkSession, silver: DataFrame, ctx: StepContext): DataFrame =
    silver.join(spark.table("silver.products").select("product_id", "category"), Seq("product_id"), "left")
      .groupBy("event_date", "category", "payer")
      .agg(sum("quantity").as("items"), sum("amount").as("revenue"))
}

/** Metadata-driven: a gold table defined entirely in the configuration, as SQL over `changed_dispensing` (the silver
  * rows of the dates being recomputed). A new table needs a new entry in conf/pipeline.json, not new code. */
class GoldSql extends GoldStep {
  def build(spark: SparkSession, silver: DataFrame, ctx: StepContext): DataFrame = {
    silver.createOrReplaceTempView("changed_dispensing"); spark.sql(ctx.param("sql"))
  }
}
