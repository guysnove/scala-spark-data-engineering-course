package cdc

import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._

/** The practical project: incremental claims processing from CDC events.
  *   sbt "runMain cdc.ClaimsCdc process 2026-11-01"         (then -02 … -05; add --crash to stop before committing progress)
  *   sbt "runMain cdc.ClaimsCdc reconcile 2026-11-02"       compare silver with the source's snapshot of that day
  *   sbt "runMain cdc.ClaimsCdc history CL0000123"          one claim's versions
  * Tables: bronze.cdc_events (every event as delivered), silver.claims_current (SCD 1, with tombstones),
  *         silver.claims_history (SCD 2), ops.applied_events (progress), ops.cdc_batches (one row per batch). */
object ClaimsCdc {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("claims-cdc")
    Seq("bronze", "silver", "ops").foreach(db => spark.sql(s"CREATE DATABASE IF NOT EXISTS $db"))
    args.toList match {
      case "process" :: day :: rest => process(spark, day, crash = rest.contains("--crash"))
      case "reconcile" :: day :: Nil => reconcile(spark, day)
      case "history" :: id :: Nil =>                                              // denial_reason exists only once the source sends it
        val cols = Seq("lsn", "op", "status", "amount", "denial_reason", "valid_from", "valid_to", "is_current").filter(spark.table("silver.claims_history").columns.contains)
        spark.table("silver.claims_history").filter(col("claim_id") === id).orderBy("lsn").select(cols.map(col): _*).show(false)
      case _ => println("usage: process <day> [--crash] | reconcile <day> | history <claim_id>")
    }
    spark.stop()
  }

  def process(spark: SparkSession, day: String, crash: Boolean): Unit = {
    import spark.implicits._
    // 1. bronze: the file as delivered, replaced if this day is loaded again; new columns allowed (schema evolution)
    val before = if (spark.catalog.tableExists("bronze.cdc_events")) spark.table("bronze.cdc_events").columns.toSet else Set.empty[String]
    val file = spark.read.option("primitivesAsString", "true").json(s"data/cdc/day=$day")          // numbers as text: exact amounts
      .withColumn("lsn", col("lsn").cast("long")).withColumn("txn_size", col("txn_size").cast("int"))
      .withColumn("commit_ts", to_timestamp(col("commit_ts"))).withColumn("amount", col("amount").cast("decimal(12,2)")).withColumn("_file_day", lit(day)).withColumn("_ingested_at", current_timestamp())
    if (before.isEmpty) file.write.format("delta").saveAsTable("bronze.cdc_events")
    else file.write.format("delta").mode("overwrite").option("replaceWhere", s"_file_day = '$day'").option("mergeSchema", "true").saveAsTable("bronze.cdc_events")
    val added = spark.table("bronze.cdc_events").columns.toSet -- before
    if (before.nonEmpty && added.nonEmpty) println(s"schema evolution: bronze.cdc_events gained ${added.mkString(", ")}")

    // 2. what is still to apply: de-duplicated, not applied before, and in complete transactions only
    val all = Cdc.dedupe(spark.table("bronze.cdc_events"))
    val applied = if (spark.catalog.tableExists("ops.applied_events")) spark.table("ops.applied_events").select("lsn") else Seq.empty[Long].toDF("lsn")
    val pending = all.join(applied, Seq("lsn"), "left_anti")
    val ready = pending.join(Cdc.completeTxns(all), Seq("txn_id")).cache()
    val maxApplied = applied.agg(max("lsn")).first().get(0) match { case null => 0L; case v => v.asInstanceOf[Long] }
    val (inFile, dups, nReady, held, late) = (file.count(), file.count() - file.dropDuplicates("lsn").count(), ready.count(), pending.count() - ready.count(), ready.filter(col("lsn") < maxApplied).count())
    println(f"batch $day: $inFile%,d events in the file ($dups duplicates); ready to apply $nReady%,d; held back $held (incomplete transactions); late $late (older than changes already applied)")
    if (nReady == 0) { println("nothing to apply"); return }

    // 3. current state, SCD 1: the latest change per claim, applied only if newer than what the table has
    spark.conf.set("spark.databricks.delta.schema.autoMerge.enabled", "true")       // let MERGE add new columns (denial_reason)
    val latest = Cdc.latestPerClaim(ready).withColumn("is_deleted", col("op") === "d")
      .drop("op", "txn_id", "txn_size", "_file_day", "_ingested_at")
    if (!spark.catalog.tableExists("silver.claims_current")) latest.limit(0).write.format("delta").saveAsTable("silver.claims_current")
    val stale = latest.join(spark.table("silver.claims_current").select(col("claim_id"), col("lsn").as("t_lsn")), "claim_id").filter(col("lsn") <= col("t_lsn")).count()
    latest.createOrReplaceTempView("latest")
    val m1 = spark.sql("""MERGE INTO silver.claims_current t USING latest s ON t.claim_id = s.claim_id
                         |WHEN MATCHED AND s.lsn > t.lsn THEN UPDATE SET *
                         |WHEN NOT MATCHED THEN INSERT *""".stripMargin).first()
    println(f"  current (SCD 1): inserted ${m1.getAs[Long]("num_inserted_rows")}%,d, updated ${m1.getAs[Long]("num_updated_rows")}%,d; skipped $stale (an equal or newer change is already there)")

    // 4. history, SCD 2: rebuild the versions of every claim this batch touches, from all its applied + ready changes
    val touched = ready.select("claim_id").distinct()
    val known = all.join(applied, Seq("lsn")).unionByName(ready.select(all.columns.map(col): _*))
    val v = Cdc.versions(known.join(touched, "claim_id")).drop("txn_id", "txn_size", "_file_day", "_ingested_at")
    if (!spark.catalog.tableExists("silver.claims_history")) v.limit(0).write.format("delta").saveAsTable("silver.claims_history")
    v.createOrReplaceTempView("versions")
    val m2 = spark.sql("""MERGE INTO silver.claims_history t USING versions s ON t.claim_id = s.claim_id AND t.lsn = s.lsn
                         |WHEN MATCHED AND NOT (t.valid_to <=> s.valid_to) THEN UPDATE SET t.valid_to = s.valid_to, t.is_current = s.is_current
                         |WHEN NOT MATCHED THEN INSERT *""".stripMargin).first()
    println(f"  history (SCD 2): inserted ${m2.getAs[Long]("num_inserted_rows")}%,d versions; updated ${m2.getAs[Long]("num_updated_rows")}%,d (closed, or re-split by a late change)")

    if (crash) throw new RuntimeException(s"simulated crash after writing silver, before recording progress for $day")

    // 5. progress: which changes are applied. Written last: if anything above fails, the next run re-applies them safely
    ready.select(col("lsn"), lit(day).as("batch")).write.format("delta").mode("append").saveAsTable("ops.applied_events")
    Seq((day, inFile, dups, nReady, held, late, m1.getAs[Long]("num_inserted_rows"), m1.getAs[Long]("num_updated_rows"), m2.getAs[Long]("num_inserted_rows"), m2.getAs[Long]("num_updated_rows")))
      .toDF("batch", "events_in_file", "duplicates", "applied", "held", "late", "current_inserted", "current_updated", "history_inserted", "history_updated")
      .withColumn("finished_at", current_timestamp()).write.format("delta").mode("append").option("mergeSchema", "true").saveAsTable("ops.cdc_batches")
    println(s"  progress recorded: $nReady changes applied in batch $day")
    reconcile(spark, day)
  }

  /** Compare silver's live claims with the source system's own snapshot of the same day. */
  def reconcile(spark: SparkSession, day: String): Unit = {
    val snap = spark.read.option("header", "true").csv(s"data/snapshots/claims_$day.csv").select(col("claim_id"), col("status"), col("amount").cast("decimal(12,2)").as("amount"))
    val mine = spark.table("silver.claims_current").filter(!col("is_deleted")).select("claim_id", "status", "amount")
    val (onlySource, onlySilver) = (snap.exceptAll(mine).count(), mine.exceptAll(snap).count())
    println(f"  reconcile with the source snapshot of $day: source ${snap.count()}%,d claims, silver ${mine.count()}%,d; rows only in source $onlySource, only in silver $onlySilver -> ${if (onlySource + onlySilver == 0) "MATCH" else "DIFFERENT"}")
  }
}
