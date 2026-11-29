package etl

import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._

/** What every step gets: who is running, for which batch date, with which configuration. */
case class StepContext(runId: String, batchDate: String, conf: StepConf, pipeline: PipelineConf) {
  def param(k: String): String = conf.params.getOrElse(k, sys.error(s"step ${conf.name}: missing param $k")).replace("${date}", batchDate)
}
case class StepResult(rowsIn: Long, rowsOut: Long, affectedDates: Seq[String] = Nil, note: String = "")

/** A step reads its inputs and writes its one target table. Steps are classes named in the configuration. */
trait Step { def run(spark: SparkSession, ctx: StepContext): StepResult }

/** Audit columns: which run wrote each row, when, and from what. */
object Audit {
  def add(df: DataFrame, ctx: StepContext, source: String): DataFrame =
    df.withColumn("_run_id", lit(ctx.runId)).withColumn("_batch_date", lit(ctx.batchDate))
      .withColumn("_loaded_at", current_timestamp()).withColumn("_source", lit(source))
}

/** The three idempotent write patterns the steps use. Running a step twice gives the same table. */
object Writers {
  private def exists(spark: SparkSession, t: String) = spark.catalog.tableExists(t)

  /** Full refresh: small reference tables. */
  def overwrite(df: DataFrame, table: String): Long = {
    df.write.format("delta").mode("overwrite").option("overwriteSchema", "true").saveAsTable(table); df.sparkSession.table(table).count()
  }

  /** Replace exactly the partitions this run is responsible for, and nothing else. */
  def replacePartitions(df: DataFrame, table: String, column: String, values: Seq[String]): Long = {
    val spark = df.sparkSession
    if (!exists(spark, table)) df.write.format("delta").partitionBy(column).saveAsTable(table)
    else df.write.format("delta").mode("overwrite").option("replaceWhere", s"$column IN (${values.map(v => s"'$v'").mkString(", ")})").saveAsTable(table)
    df.count()
  }

  /** Upsert by key: insert new keys, update keys whose content changed (by _row_hash), leave the rest alone.
    * Returns (inserted, updated). */
  def merge(df: DataFrame, table: String, key: String): (Long, Long) = {
    val spark = df.sparkSession
    if (!exists(spark, table)) df.limit(0).write.format("delta").saveAsTable(table)
    df.createOrReplaceTempView("_merge_source")
    val m = spark.sql(s"""MERGE INTO $table t USING _merge_source s ON t.$key = s.$key
                         |WHEN MATCHED AND t._row_hash <> s._row_hash THEN UPDATE SET *
                         |WHEN NOT MATCHED THEN INSERT *""".stripMargin).first()
    (m.getAs[Long]("num_inserted_rows"), m.getAs[Long]("num_updated_rows"))
  }
}
