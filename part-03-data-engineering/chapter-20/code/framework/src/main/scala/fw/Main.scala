package fw

import org.apache.spark.sql.functions._

/** The framework's command line. The same commands for every pipeline and every environment:
  *   sbt "runMain fw.Main conf/env/dev.json conf/pipelines/insurance.json validate"
  *   sbt "runMain fw.Main <env> <spec> run [dataset,…]"
  *   sbt "runMain fw.Main <env> <spec> reprocess <dataset> [--from yyyy-MM-dd]"
  *   sbt "runMain fw.Main <env> <spec> status | catalog" */
object Main {
  def main(args: Array[String]): Unit = {
    val (env, spec) = (Env.load(args(0)), Spec.load(args(1)))
    val cmd = args.drop(2).toList
    val problems = Validate(spec, env)
    if (cmd.headOption.contains("validate") || problems.nonEmpty) {
      println(s"pipeline ${spec.name} (owner ${spec.owner}), environment ${env.name}: ${spec.datasets.size} datasets")
      if (problems.isEmpty) println("configuration valid") else { problems.foreach(p => println(s"  INVALID: $p")); println(s"${problems.size} problem(s): nothing was run"); sys.exit(2) }
      if (cmd.headOption.contains("validate")) return
    }
    if (cmd.headOption.contains("catalog")) { Catalog.write(spec, env, "docs/catalog.md"); return }
    val spark = Common.session("fw-" + spec.name)
    val ctx = RunContext("run-" + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")), env, spec)
    val results = cmd match {
      case "run" :: Nil => Lifecycle.run(spark, ctx)
      case "run" :: names :: Nil => Lifecycle.run(spark, ctx, Some(names.split(",").toSet))
      case "reprocess" :: name :: rest => Reprocess(spark, ctx, name, rest.sliding(2).collectFirst { case List("--from", d) => d })
      case "status" :: Nil => status(spark, ctx); Nil
      case _ => println("usage: validate | run [datasets] | reprocess <dataset> [--from yyyy-MM-dd] | status | catalog"); Nil
    }
    if (results.nonEmpty) {
      println(f"\n${ctx.runId} (${env.name}) summary")
      println(f"${"dataset"}%-15s ${"status"}%-11s ${"read"}%7s ${"dropped"}%7s ${"quarant."}%8s ${"inserted"}%8s ${"updated"}%7s ${"secs"}%6s  note")
      for (m <- results) println(f"${m.dataset}%-15s ${m.status}%-11s ${m.read}%7d ${m.dropped}%7d ${m.quarantined}%8d ${m.inserted}%8d ${m.updated}%7d ${m.seconds}%6.1f  ${m.note.take(70)}")
    }
    spark.stop()
    if (results.exists(_.status == "FAILED")) sys.exit(1)
  }

  def status(spark: org.apache.spark.sql.SparkSession, ctx: RunContext): Unit = {
    spark.table(Audit.ops(ctx, "fw_runs")).groupBy("run_id").pivot("dataset", ctx.spec.datasets.map(_.name)).agg(first("status"))
      .orderBy("run_id").show(false)
  }
}

/** Reprocessing: forget that some input was processed, then run that dataset and everything downstream again.
  * Safe because writes are idempotent: merge compares hashes; overwrite replaces. */
object Reprocess {
  def apply(spark: org.apache.spark.sql.SparkSession, ctx: RunContext, name: String, from: Option[String]): Seq[Metrics] = {
    val d = ctx.spec.dataset(name)
    d.source.kind match {
      case "csv" | "json" =>
        val cond = from.fold("true")(f => s"regexp_extract(file, '(\\\\d{4}-\\\\d{2}-\\\\d{2})', 1) >= '$f'")
        val n = spark.sql(s"DELETE FROM ${Audit.ops(ctx, "fw_files")} WHERE dataset = '$name' AND $cond").first().getLong(0)
        println(s"reprocess $name: $n file(s) removed from the manifest${from.fold("")(f => s" (from $f)")}")
      case "jdbc" =>
        import spark.implicits._
        Seq((name, from.fold("1900-01-01 00:00:00")(_ + " 00:00:00"), ctx.runId)).toDF("dataset", "value", "run_id").withColumn("committed_at", current_timestamp())
          .write.format("delta").mode("append").saveAsTable(Audit.ops(ctx, "fw_watermarks"))
        println(s"reprocess $name: watermark reset to ${from.getOrElse("the beginning")}")
      case _ => println(s"reprocess $name: ${d.source.kind} sources are always recomputed")
    }
    def downstream(n: String): Set[String] = ctx.spec.datasets.filter(_.dependsOn.contains(n)).flatMap(x => downstream(x.name) + x.name).toSet
    Lifecycle.run(spark, ctx, Some(downstream(name) + name))
  }
}

/** Documentation generated from the configuration, so it can't go out of date. */
object Catalog {
  def write(spec: PipelineSpec, env: Env, path: String): Unit = {
    val sb = new StringBuilder(s"# Data catalog: ${spec.name}\n\nOwner: ${spec.owner}. Generated from the pipeline specification; do not edit by hand.\n")
    for (d <- Lifecycle.order(spec)) {
      sb ++= s"\n## ${d.name}\n\n${d.description}\n\n- Source: ${d.source.kind} ${d.source.options.filterNot(_._1.matches("user|password")).map { case (k, v) => s"$k=`$v`" }.mkString(", ")}\n"
      sb ++= s"- Target: `${d.target.table}` (${d.target.mode}${if (d.target.keys.nonEmpty) " on " + d.target.keys.mkString(", ") else ""})\n"
      if (d.dependsOn.nonEmpty) sb ++= s"- Depends on: ${d.dependsOn.mkString(", ")}\n"
      if (d.transforms.nonEmpty) sb ++= s"- Transforms: ${d.transforms.map(t => s"${t.kind}(${t.args.map { case (k, v) => s"$k=$v" }.mkString("; ")})").mkString(" → ")}\n"
      if (d.mapping.nonEmpty) { sb ++= "\n| Column | Type | From |\n|---|---|---|\n"; d.mapping.foreach(m => sb ++= s"| ${m.target} | ${m.dataType} | `${m.expr}` |\n") }
      if (d.rules.nonEmpty) { sb ++= "\n| Rule | Severity | Condition |\n|---|---|---|\n"; d.rules.foreach(r => sb ++= s"| ${r.name} | ${r.severity} | `${r.expr}` |\n") }
    }
    val f = new java.io.File(path); f.getParentFile.mkdirs(); java.nio.file.Files.writeString(f.toPath, sb.toString)
    println(s"wrote $path: ${spec.datasets.size} datasets, ${sb.count(_ == '\n')} lines")
  }
}
