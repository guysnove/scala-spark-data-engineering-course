package dq

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

/** What happens after validation: repair what an agreed rule can fix, release a held batch after review, and Delta CHECK
  * constraints as a last line of defence.
  *   sbt "runMain dq.Remediation repair"              re-validate quarantined rows after agreed corrections
  *   sbt "runMain dq.Remediation release 2026-11-02"  publish a held batch after review (safe to run twice)
  *   sbt "runMain dq.Remediation constraints"         what a table constraint does with a bad write */
object Remediation {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("remediation")
    args.toList match {
      case "repair" :: Nil => repair(spark)
      case "release" :: day :: Nil => release(spark, day); release(spark, day)
      case "constraints" :: Nil => constraints(spark)
      case _ => println("usage: repair | release yyyy-MM-dd | constraints")
    }
    spark.stop()
  }

  /** Corrections agreed with the producer, written down: each one fixes a known, unambiguous mistake. Nothing is guessed. */
  def repair(spark: SparkSession): Unit = {
    import spark.implicits._
    val q = spark.table("dq.quarantine").filter("batch = '2026-11-02'")
    val raw = spark.read.option("primitivesAsString", "true").json(q.select("raw").as[String])
    println(f"quarantined in batch 2026-11-02: ${raw.count()}%,d rows")
    val fixed = raw
      .withColumn("status", when(col("status") === "PAYED", lit("PAID")).otherwise(col("status")))                // agreed: a known misspelling
      .withColumn("diagnosis_code", when(col("diagnosis_code").rlike("^dx [a-z]{3} [0-9]{1,2}$"),                     // agreed: same code, wrong format
        format_string("DX-%s-%02d", upper(split(col("diagnosis_code"), " ").getItem(1)), split(col("diagnosis_code"), " ").getItem(2).cast("int")))
        .otherwise(col("diagnosis_code")))
    val o = Validator.validate(spark, fixed, Contract.load(QualityPipeline.contractPath), "2026-11-02")
    println(f"after the agreed corrections: ${o.valid.count()}%,d now pass every rule; ${o.invalid.count()}%,d still invalid")
    println("-- why the rest still fail (a row can have several reasons): these need the producer, not a rule")
    o.invalid.select(explode(col("errors")).as("rule")).groupBy("rule").count().orderBy(desc("count")).show(false)
  }

  /** A person reviewed the held batch and accepted its valid rows. MERGE on the key makes the release idempotent. */
  def release(spark: SparkSession, day: String): Unit = {
    val m = spark.sql(s"""MERGE INTO silver.claims t USING (SELECT * FROM dq.held WHERE batch = '$day') s ON t.claim_id = s.claim_id
                         |WHEN NOT MATCHED THEN INSERT *""".stripMargin).first()
    val inserted = m.getAs[Long]("num_inserted_rows")
    if (inserted > 0) spark.sql(s"INSERT INTO dq.batches SELECT '$day', 'RELEASED (after review)', input, valid, invalid, duplicates_removed, current_timestamp() FROM dq.batches WHERE batch = '$day' AND status LIKE 'HELD%'")
    println(f"release $day: $inserted%,d rows inserted into silver.claims; silver.claims now ${spark.table("silver.claims").count()}%,d rows")
  }

  /** A CHECK constraint is enforced on every write: one violating row fails the whole write, and nothing is written. */
  def constraints(spark: SparkSession): Unit = {
    spark.sql("CREATE DATABASE IF NOT EXISTS demo"); spark.sql("DROP TABLE IF EXISTS demo.payments")
    spark.sql("CREATE TABLE demo.payments (claim_id STRING, allowed DECIMAL(12,2), paid DECIMAL(12,2)) USING delta")
    spark.sql("ALTER TABLE demo.payments ADD CONSTRAINT paid_le_allowed CHECK (paid <= allowed)")
    val rows = spark.read.option("primitivesAsString", "true").json("data/incoming/claims_2026-11-01")
      .select(col("claim_id"), col("allowed").cast("decimal(12,2)").as("allowed"), col("paid").cast("decimal(12,2)").as("paid"))
    println(f"writing ${rows.count()}%,d rows, of which ${rows.filter("paid > allowed").count()}%,d break the constraint")
    try rows.write.format("delta").mode("append").saveAsTable("demo.payments")
    catch { case e: Exception => println("write FAILED: " + e.getMessage.linesIterator.next().take(150)) }
    println(f"rows in demo.payments: ${spark.table("demo.payments").count()}%,d  (all or nothing)")
    rows.filter("paid <= allowed").write.format("delta").mode("append").saveAsTable("demo.payments")
    println(f"after writing only the rows that pass: ${spark.table("demo.payments").count()}%,d")
  }
}
