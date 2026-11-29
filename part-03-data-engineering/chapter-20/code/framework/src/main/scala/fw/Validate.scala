package fw

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.catalyst.parser.CatalystSqlParser

/** Configuration validation: find every mistake in a spec before any data is touched. Returns a list of problems;
  * empty means valid. Parsing SQL expressions and types uses Spark's own parser, without running anything. */
object Validate {
  val sources = Set("csv", "json", "jdbc", "sql", "delta")
  val modes = Set("append", "overwrite", "merge")

  def apply(spec: PipelineSpec, env: Env): Seq[String] = {
    val names = spec.datasets.map(_.name)
    val p = scala.collection.mutable.ArrayBuffer.empty[String]
    def chk(ok: Boolean, msg: => String) = if (!ok) p += msg
    chk(spec.name.nonEmpty, "pipeline has no name"); chk(spec.owner.nonEmpty, "pipeline has no owner")
    names.diff(names.distinct).distinct.foreach(n => p += s"dataset '$n' is defined twice")
    for (d <- spec.datasets) {
      val at = s"dataset '${d.name}'"
      chk(sources(d.source.kind), s"$at: unknown source type '${d.source.kind}' (known: ${sources.toSeq.sorted.mkString(", ")})")
      chk(modes(d.target.mode), s"$at: unknown target mode '${d.target.mode}'")
      chk(d.target.table.count(_ == '.') == 1, s"$at: target table '${d.target.table}' must be database.table")
      chk(d.target.mode != "merge" || d.target.keys.nonEmpty, s"$at: mode merge needs keys")
      d.dependsOn.filterNot(names.contains).foreach(x => p += s"$at: depends on unknown dataset '$x'")
      for (m <- d.mapping) {
        try CatalystSqlParser.parseDataType(m.dataType) catch { case _: Exception => p += s"$at: column ${m.target}: unknown type '${m.dataType}'" }
        try CatalystSqlParser.parseExpression(m.expr) catch { case e: Exception => p += s"$at: column ${m.target}: invalid expression '${m.expr}'" }
      }
      d.target.keys.filterNot(k => d.mapping.isEmpty || d.mapping.exists(_.target == k)).foreach(k => p += s"$at: key '$k' is not a mapped column")
      for (r <- d.rules) {
        chk(Set("error", "warn")(r.severity), s"$at: rule ${r.name}: severity must be error or warn")
        try CatalystSqlParser.parseExpression(r.expr) catch { case _: Exception => p += s"$at: rule ${r.name}: invalid expression '${r.expr}'" }
      }
      d.transforms.filterNot(t => Transforms.known(t.kind)).foreach(t => p += s"$at: unknown transform '${t.kind}' (known: ${Transforms.names.mkString(", ")}, or a class name)")
      // every ${env:…} placeholder must exist in this environment (secrets are checked at run time, not here)
      for (v <- d.source.options.values) try env.resolve(v, secrets = false) catch { case e: IllegalArgumentException => p += s"$at: ${e.getMessage}" }
    }
    try Lifecycle.order(spec) catch { case e: Exception => p += e.getMessage }
    p.toSeq
  }
}
