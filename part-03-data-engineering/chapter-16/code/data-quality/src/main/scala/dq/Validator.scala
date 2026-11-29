package dq

import org.apache.spark.sql.{Column, DataFrame, SparkSession}
import org.apache.spark.sql.functions._

/** Applies a contract to a batch: schema check, typed conversion, row rules (errors and warnings), duplicates, dataset checks. */
object Validator {
  case class Outcome(valid: DataFrame, invalid: DataFrame, ruleStats: DataFrame, checks: Seq[(Check, Double, String)], duplicatesRemoved: Long, input: Long)

  /** 1. Schema: does the incoming data have every contract field, and anything unexpected? */
  def schemaProblems(df: DataFrame, c: Contract): Seq[String] = {
    val cols = df.columns.toSet
    c.fields.filter(f => f.required && !cols(f.name)).map(f => s"missing required field '${f.name}'") ++
      cols.filterNot(n => c.fields.exists(_.name == n)).toSeq.sorted.map(n => s"unexpected field '$n'")
  }

  /** 2. Row rules generated from the contract's fields, plus its explicit rules. Each is (name, dimension, severity, passes?). */
  def rowRules(c: Contract, batchDate: String): Seq[(String, String, String, Column)] = {
    c.fields.flatMap { f =>
      val raw = col(s"`_raw_${f.name}`"); val typed = col(f.name)
      (if (f.required) Seq((s"${f.name}_required", "completeness", "error", raw.isNotNull && trim(raw) =!= "")) else Nil) ++
      (if (f.dataType != "string") Seq((s"${f.name}_type", "validity", "error", raw.isNull || typed.isNotNull)) else Nil) ++
      f.pattern.map(p => (s"${f.name}_format", "validity", "error", raw.isNull || raw.rlike(p))).toSeq ++
      (if (f.allowed.nonEmpty) Seq((s"${f.name}_allowed", "validity", "error", raw.isNull || typed.isin(f.allowed: _*))) else Nil) ++
      f.min.map(m => (s"${f.name}_min", "validity", "error", typed.isNull || typed >= m)).toSeq ++
      f.references.map(ref => (s"${f.name}_exists", "integrity", "error", raw.isNull || col(s"_ref_${f.name}"))).toSeq
    } ++ c.rules.map(r => (r.name, r.dimension, r.severity, coalesce(expr(r.expr.replace("${batch_date}", batchDate)), lit(true))))
  }

  def validate(spark: SparkSession, raw: DataFrame, c: Contract, batchDate: String): Outcome = {
    val input = raw.count()
    // exact duplicates: keep one copy, count the rest
    val dedup = raw.dropDuplicates(); val duplicatesRemoved = input - dedup.count()
    // typed columns next to the raw text (so a failed cast is visible as raw not null, typed null)
    var df = dedup.select(c.fields.flatMap(f => Seq(col(f.name).as(s"_raw_${f.name}"),
      (if (f.dataType == "string") col(f.name) else expr(s"try_cast(`${f.name}` AS ${f.dataType})")).as(f.name))): _*)
    // referential integrity: a boolean column per reference, from a left join to the reference table
    for (f <- c.fields; ref <- f.references) {
      val Array(t, k) = ref.split("\\."); val keys = spark.read.parquet(s"data/reference/$t").select(col(k).as(s"_k_${f.name}")).distinct()
      df = df.join(broadcast(keys), df(f.name) === keys(s"_k_${f.name}"), "left").withColumn(s"_ref_${f.name}", col(s"_k_${f.name}").isNotNull).drop(s"_k_${f.name}")
    }
    val rules = rowRules(c, batchDate)
    val failedErrors = array_compact(array(rules.filter(_._3 == "error").map { case (n, _, _, ok) => when(!ok, lit(n)) }: _*))
    val failedWarns = array_compact(array(rules.filter(_._3 == "warn").map { case (n, _, _, ok) => when(!ok, lit(n)) }: _*))
    val checked = df.withColumn("_dq_errors", failedErrors).withColumn("_dq_warnings", failedWarns).cache()
    // conflicting duplicates: the same key with different content -> all copies invalid
    val keyCount = checked.groupBy(c.primaryKey.map(col): _*).agg(count(lit(1)).as("_n"))
    val withDup = checked.join(keyCount, c.primaryKey).withColumn("_dq_errors", when(col("_n") > 1, array_union(col("_dq_errors"), array(lit("conflicting_duplicate")))).otherwise(col("_dq_errors"))).drop("_n").cache()
    val fieldCols = c.fields.map(f => col(f.name))
    val valid = withDup.filter(size(col("_dq_errors")) === 0).select(fieldCols :+ col("_dq_warnings"): _*)
    val invalid = withDup.filter(size(col("_dq_errors")) > 0)
      .select(to_json(struct(c.fields.map(f => col(s"_raw_${f.name}").as(f.name)): _*)).as("raw"), col("_dq_errors").as("errors"), col(c.primaryKey.head).as("key"))
    // per-rule statistics
    val n = withDup.count()
    val ruleStats = spark.createDataFrame(rules.map { case (name, dim, sev, _) => (name, dim, sev) }).toDF("rule", "dimension", "severity")
      .join(withDup.select(explode(array_union(col("_dq_errors"), col("_dq_warnings"))).as("rule")).groupBy("rule").count(), Seq("rule"), "left")
      .select(col("rule"), col("dimension"), col("severity"), coalesce(col("count"), lit(0L)).as("failed"), round(coalesce(col("count"), lit(0L)) / n * 100, 3).as("failed_pct"))
    // dataset-level checks with thresholds
    val validN = valid.count()
    val now = java.time.LocalDate.parse(batchDate).plusDays(1).atTime(6, 0).toInstant(java.time.ZoneOffset.UTC)   // the run: 06:00 UTC the next day
    val checks = c.checks.map { ch => val v = metric(ch.metric, raw, withDup, validN, n, now); (ch, v, status(ch, v)) }
    Outcome(valid, invalid, ruleStats, checks, duplicatesRemoved, input)
  }

  def metric(m: String, raw: DataFrame, checked: DataFrame, validN: Long, n: Long, now: java.time.Instant): Double = {
    val arg = "\\((.*)\\)".r.findFirstMatchIn(m).map(_.group(1))
    m.takeWhile(_ != '(') match {
      case "non_null_rate" => checked.agg(avg(when(col(s"`_raw_${arg.get}`").isNotNull && trim(col(s"`_raw_${arg.get}`")) =!= "", 1.0).otherwise(0.0))).first().getDouble(0)
      case "duplicate_rate" => val k = arg.get; val t = raw.count(); (t - raw.select(k).distinct().count()).toDouble / t
      case "orphan_rate" => checked.agg(avg(when(col(s"_ref_${arg.get}"), 0.0).otherwise(1.0))).first().getDouble(0)
      case "row_count" => raw.count().toDouble
      case "hours_since_latest" => checked.agg(max(col(arg.get))).first().getTimestamp(0) match {
        case null => Double.MaxValue; case t => (now.toEpochMilli - t.getTime) / 3.6e6 }
      case "valid_rate" => validN.toDouble / n
    }
  }
  def status(c: Check, v: Double): String =
    if (c.failBelow.exists(v < _) || c.failAbove.exists(v > _)) "FAIL"
    else if (c.warnBelow.exists(v < _) || c.warnAbove.exists(v > _)) "WARN" else "PASS"
}
