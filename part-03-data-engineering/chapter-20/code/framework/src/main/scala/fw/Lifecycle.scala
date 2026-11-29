package fw

import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._

case class RunContext(runId: String, env: Env, spec: PipelineSpec)
case class Metrics(dataset: String, status: String, read: Long, dropped: Long, quarantined: Long, valid: Long, written: Long,
                   inserted: Long, updated: Long, reconciled: Boolean, seconds: Double, note: String)

/** The pipeline lifecycle, the same for every dataset:
  *   read (incremental) -> map schema -> transform -> validate (quarantine) -> write -> reconcile -> commit progress -> audit
  * Datasets run in dependency order; a failure is isolated to its dataset and everything that depends on it. */
object Lifecycle {
  def order(spec: PipelineSpec): Seq[Dataset] = {
    var done = Vector.empty[Dataset]; var left = spec.datasets
    while (left.nonEmpty) {
      val ready = left.filter(_.dependsOn.forall(d => done.exists(_.name == d)))
      if (ready.isEmpty) throw new IllegalArgumentException(s"dependency cycle between datasets: ${left.map(_.name).mkString(", ")}")
      done ++= ready; left = left.filterNot(ready.contains)
    }
    done
  }

  def run(spark: SparkSession, ctx: RunContext, only: Option[Set[String]] = None): Seq[Metrics] = {
    Seq("ops", "quarantine") ++ ctx.spec.datasets.map(_.target.table.split("\\.")(0)) foreach (db => spark.sql(s"CREATE DATABASE IF NOT EXISTS ${ctx.env.db(db)}"))
    val results = scala.collection.mutable.LinkedHashMap.empty[String, Metrics]
    for (d <- order(ctx.spec) if only.forall(_(d.name))) {
      val t0 = System.nanoTime()
      val blocked = d.dependsOn.filter(x => results.get(x).exists(m => m.status == "FAILED" || m.status == "SKIPPED"))
      val m = if (blocked.nonEmpty) Metrics(d.name, "SKIPPED", 0, 0, 0, 0, 0, 0, 0, false, 0, s"upstream failed: ${blocked.mkString(", ")}")
      else try runDataset(spark, ctx, d, t0) catch { case e: Exception =>
        val msg = s"${e.getClass.getSimpleName}: ${Option(e.getMessage).getOrElse("").linesIterator.nextOption().getOrElse("").take(160)}"
        Log.event(ctx, d.name, "failed", "error" -> msg)
        Metrics(d.name, "FAILED", 0, 0, 0, 0, 0, 0, 0, false, (System.nanoTime() - t0) / 1e9, msg)
      }
      results(d.name) = m
      Audit.record(spark, ctx, m)
    }
    results.values.toSeq
  }

  def runDataset(spark: SparkSession, ctx: RunContext, d: Dataset, t0: Long): Metrics = {
    def secs = (System.nanoTime() - t0) / 1e9
    val r = Readers.forKind(d.source.kind).read(spark, ctx, d)
    if (r.df.columns.isEmpty) { Log.event(ctx, d.name, "read", "rows" -> 0, "note" -> r.note); return Metrics(d.name, "NO NEW DATA", 0, 0, 0, 0, 0, 0, 0, true, secs, r.note) }
    val input = r.df.cache(); val read = input.count()
    Log.event(ctx, d.name, "read", "rows" -> read, "note" -> r.note)
    val mapped = Mapping(input, d.mapping)
    val transformed = d.transforms.foldLeft(mapped)((df, s) => Transforms.get(s.kind)(spark, ctx, df, s.args)).cache()
    val afterTransforms = transformed.count()
    val (valid0, bad) = Rules(transformed, d.rules)
    val valid = valid0.withColumn("_run_id", lit(ctx.runId)).withColumn("_loaded_at", current_timestamp()).cache()
    val (nValid, nBad) = (valid.count(), bad.count())
    if (nBad > 0) bad.select(lit(ctx.runId).as("run_id"), col("_errors").as("errors"), to_json(struct(transformed.columns.filterNot(_.startsWith("_")).map(col): _*)).as("row"))
      .write.format("delta").mode("append").saveAsTable(s"${ctx.env.db("quarantine")}.${d.name}")
    Log.event(ctx, d.name, "validated", "valid" -> nValid, "quarantined" -> nBad, "dropped_by_transforms" -> (read - afterTransforms))
    val table = ctx.env.table(d.target.table)
    val before = if (spark.catalog.tableExists(table)) spark.table(table).count() else 0L
    val w = Writers.write(spark, valid, table, d.target)
    val after = spark.table(table).count()
    // reconciliation controls: every input row is accounted for, and the target changed by exactly what we wrote
    val inputOk = read == nValid + nBad + (read - afterTransforms)
    val targetOk = d.target.mode match { case "overwrite" => after == nValid; case _ => after - before == w.inserted }
    Log.event(ctx, d.name, "written", "table" -> table, "mode" -> d.target.mode, "inserted" -> w.inserted, "updated" -> w.updated, "target_rows" -> after, "reconciled" -> (inputOk && targetOk))
    if (!(inputOk && targetOk)) throw new IllegalStateException(s"reconciliation failed: read $read, valid $nValid, quarantined $nBad, target $before -> $after, inserted ${w.inserted}")
    Audit.commit(spark, ctx, d.name, r)                                      // progress last
    Metrics(d.name, "SUCCEEDED", read, read - afterTransforms, nBad, nValid, w.written, w.inserted, w.updated, true, secs, r.note)
  }
}
