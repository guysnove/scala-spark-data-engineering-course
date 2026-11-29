package dq

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

/** The practical project: validate each daily claims batch against its contract, publish valid rows, quarantine invalid ones,
  * record metrics and check results, apply quality gates, and raise alerts.
  *   sbt "runMain dq.QualityPipeline 2026-11-01"   (then -02, -03)
  *   sbt "runMain dq.QualityPipeline report" */
object QualityPipeline {
  val contractPath = "contracts/claims.v1.json"

  def main(args: Array[String]): Unit = {
    val spark = Common.session("quality-pipeline")
    Seq("silver", "dq").foreach(db => spark.sql(s"CREATE DATABASE IF NOT EXISTS $db"))
    args.headOption match {
      case Some("report") => report(spark)
      case Some(day) => run(spark, day)
      case None => println("usage: yyyy-MM-dd | report")
    }
    spark.stop()
  }

  def alert(spark: SparkSession, batch: String, level: String, message: String): Unit = {
    import spark.implicits._
    Seq((batch, level, message, new java.sql.Timestamp(System.currentTimeMillis()))).toDF("batch", "level", "message", "raised_at")
      .write.format("delta").mode("append").saveAsTable("dq.alerts")
    // what would be posted to a chat channel or paging tool (here written to a file: no external service is called)
    val payload = s"""{"severity":"$level","source":"claims","batch":"$batch","text":${"\"" + message.replace("\"", "'") + "\""}}"""
    java.nio.file.Files.createDirectories(java.nio.file.Paths.get("data/alerts"))
    java.nio.file.Files.writeString(java.nio.file.Paths.get(s"data/alerts/claims_${batch}_$level.json"), payload)
    println(s"ALERT [$level] $message")
  }

  def logBatch(spark: SparkSession, batch: String, status: String, input: Long, valid: Long, invalid: Long, dups: Long): Unit = {
    import spark.implicits._
    Seq((batch, status, input, valid, invalid, dups, new java.sql.Timestamp(System.currentTimeMillis()))).toDF("batch", "status", "input", "valid", "invalid", "duplicates_removed", "logged_at")
      .write.format("delta").mode("append").saveAsTable("dq.batches")
  }

  def run(spark: SparkSession, day: String): Unit = {
    val c = Contract.load(contractPath)
    val raw = spark.read.option("primitivesAsString", "true").json(s"data/incoming/claims_$day")    // keep the text exactly as sent
    println(s"batch $day: ${raw.count()} rows; contract ${c.name} v${c.version} (owner: ${c.owner})")

    // 1. schema validation against the contract: a breaking change rejects the whole batch
    val problems = Validator.schemaProblems(raw, c)
    if (problems.nonEmpty) {
      problems.foreach(p => println(s"  schema: $p"))
      logBatch(spark, day, "REJECTED (contract)", raw.count(), 0, 0, 0)
      alert(spark, day, "CRITICAL", s"batch $day breaks contract ${c.name} v${c.version}: ${problems.mkString("; ")}. Nothing loaded; contact ${c.owner}.")
      return
    }
    // 2. row rules, duplicates and dataset checks
    val o = Validator.validate(spark, raw, c, day)
    val (validN, invalidN) = (o.valid.count(), o.invalid.count())
    println(f"  input ${o.input}%,d = valid $validN%,d + invalid $invalidN%,d + exact duplicates removed ${o.duplicatesRemoved}%,d  -> ${if (o.input == validN + invalidN + o.duplicatesRemoved) "reconciled" else "MISMATCH"}")
    o.ruleStats.filter("failed > 0").orderBy(desc("failed")).show(false)
    for ((ch, v, st) <- o.checks) println(f"  check ${ch.name}%-20s ${ch.dimension}%-13s ${ch.metric}%-36s = ${v}%12.4f  $st")
    // 3. record everything
    o.invalid.withColumn("batch", lit(day)).write.format("delta").mode("append").saveAsTable("dq.quarantine")
    o.ruleStats.withColumn("batch", lit(day)).write.format("delta").mode("append").saveAsTable("dq.rule_metrics")
    import spark.implicits._
    o.checks.map { case (ch, v, st) => (day, ch.name, ch.dimension, ch.metric, v, st) }.toDF("batch", "check", "dimension", "metric", "value", "status")
      .write.format("delta").mode("append").saveAsTable("dq.check_results")
    // 4. the quality gate: any FAIL holds the batch back; warnings pass with an alert
    val fails = o.checks.filter(_._3 == "FAIL"); val warns = o.checks.filter(_._3 == "WARN")
    if (fails.nonEmpty) {
      o.valid.withColumn("batch", lit(day)).write.format("delta").mode("append").saveAsTable("dq.held")
      logBatch(spark, day, "HELD (quality gate)", o.input, validN, invalidN, o.duplicatesRemoved)
      alert(spark, day, "ERROR", s"batch $day held back: ${fails.map(f => f"${f._1.name}=${f._2}%.4f").mkString(", ")}. Valid rows kept in dq.held for review.")
    } else {
      o.valid.withColumn("batch", lit(day)).write.format("delta").mode("append").saveAsTable("silver.claims")
      logBatch(spark, day, "PUBLISHED", o.input, validN, invalidN, o.duplicatesRemoved)
      if (warns.nonEmpty) alert(spark, day, "WARNING", s"batch $day published with warnings: ${warns.map(w => f"${w._1.name}=${w._2}%.4f").mkString(", ")}")
      println(f"  published $validN%,d rows to silver.claims")
    }
  }

  def report(spark: SparkSession): Unit = {
    println("-- batches"); spark.sql("SELECT batch, status, input, valid, invalid, duplicates_removed FROM dq.batches ORDER BY batch").show(false)
    println("-- check results by batch")
    spark.sql("""SELECT check, dimension, max_by(status, batch = '2026-11-01') AS b1, max_by(status, batch = '2026-11-02') AS b2
                |FROM dq.check_results GROUP BY 1, 2 ORDER BY 2, 1""".stripMargin).show(false)
    println("-- rule failure rates by batch (%)")
    spark.sql("""SELECT rule, dimension, severity, sum(CASE WHEN batch = '2026-11-01' THEN failed_pct END) AS b1_pct,
                |       sum(CASE WHEN batch = '2026-11-02' THEN failed_pct END) AS b2_pct
                |FROM dq.rule_metrics GROUP BY 1, 2, 3 HAVING sum(failed) > 0 ORDER BY b2_pct DESC""".stripMargin).show(false)
    println("-- quarantine examples"); spark.sql("SELECT batch, errors, raw FROM dq.quarantine ORDER BY size(errors) DESC, key LIMIT 3").show(false)
    println("-- alerts"); spark.sql("SELECT batch, level, message FROM dq.alerts ORDER BY raised_at").show(false)
  }
}
