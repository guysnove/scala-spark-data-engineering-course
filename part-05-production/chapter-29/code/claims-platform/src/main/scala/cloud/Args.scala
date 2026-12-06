package cloud

/** Job parameters as --key=value. A job definition passes them; nothing about an environment is hard-coded. */
final case class Args(values: Map[String, String]) {
  def apply(k: String): String = values.getOrElse(k, sys.error(s"missing parameter --$k=..."))
  def get(k: String): Option[String] = values.get(k)
}
object Args {
  def parse(a: Array[String]): Args = Args(a.toSeq.map { s =>
    require(s.startsWith("--") && s.contains("="), s"parameters look like --key=value, got: $s")
    val (k, v) = s.drop(2).span(_ != '='); k -> v.drop(1)
  }.toMap)
}

/** One JSON object per event: printed to stdout (driver log, delivered to a Unity Catalog volume) and kept by the caller.
  * Chapter 29: every line starts with a UTC timestamp, a level and the component, so a log search can filter and sort
  * without parsing free text: {"ts":"2026-12-06T15:02:11.204Z","level":"INFO","component":"pipeline","run":"...","event":"start",...} */
object Log {
  @volatile var component = "pipeline"
  def line(fields: (String, Any)*): String = raw(Seq("ts" -> java.time.Instant.now().toString,
    "level" -> fields.collectFirst { case ("level", l) => l }.getOrElse("INFO"), "component" -> component) ++ fields.filterNot(_._1 == "level"): _*)
  def raw(fields: (String, Any)*): String = fields.map { case (k, x) =>
    val v = x match { case n: Number => n.toString; case b: Boolean => b.toString; case s => "\"" + String.valueOf(s).replace("\"", "'") + "\"" }
    "\"" + k + "\":" + v
  }.mkString("{", ",", "}")
  def apply(fields: (String, Any)*): Unit = println(line(fields: _*))
}

/** Replace a table's rows. The first time (no table yet) it creates the table; after that it only replaces data
  * (INSERT OVERWRITE by column name), which needs MODIFY on the table, not ownership. Chapter 28: the pipeline runs as
  * its environment's CI/CD identity, which may change data but doesn't own the tables. */
object Replace {
  def apply(df: org.apache.spark.sql.DataFrame, table: String, format: String = "delta"): Unit =
    if (df.sparkSession.catalog.tableExists(table)) df.select(df.sparkSession.table(table).columns.map(org.apache.spark.sql.functions.col): _*).write.mode("overwrite").insertInto(table)
    else df.write.format(format).saveAsTable(table)
}
