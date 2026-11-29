package cdc

import org.apache.spark.sql.DataFrame
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._

/** The incremental logic as plain DataFrame functions, so it can be unit-tested without tables. */
object Cdc {
  /** At-least-once delivery: the same change can arrive twice. The log sequence number (lsn) identifies a change. */
  def dedupe(events: DataFrame): DataFrame = events.dropDuplicates("lsn")

  /** Transaction consistency: apply a transaction only when all its events have arrived (txn_size of them). */
  def completeTxns(allEvents: DataFrame): DataFrame =
    allEvents.groupBy("txn_id", "txn_size").agg(count(lit(1)).as("arrived")).filter(col("arrived") === col("txn_size")).select("txn_id")

  /** Event ordering: never trust file order. The latest change per claim is the one with the highest lsn. */
  def latestPerClaim(events: DataFrame): DataFrame =
    events.withColumn("_rn", row_number().over(Window.partitionBy("claim_id").orderBy(desc("lsn")))).filter(col("_rn") === 1).drop("_rn")

  /** SCD type 2 versions: one row per change, valid from its commit time until the next change of the same claim. */
  def versions(events: DataFrame): DataFrame = {
    val w = Window.partitionBy("claim_id").orderBy("lsn")
    events.withColumn("valid_from", col("commit_ts"))
      .withColumn("valid_to", lead(col("commit_ts"), 1).over(w))
      .withColumn("is_current", col("valid_to").isNull)
      .withColumn("is_deleted", col("op") === "d")
  }
}
