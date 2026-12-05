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

/** One JSON object per event: printed to stdout (driver log, delivered to a Unity Catalog volume) and kept by the caller. */
object Log {
  def line(fields: (String, Any)*): String = fields.map { case (k, x) =>
    val v = x match { case n: Number => n.toString; case b: Boolean => b.toString; case s => "\"" + String.valueOf(s).replace("\"", "'") + "\"" }
    "\"" + k + "\":" + v
  }.mkString("{", ",", "}")
  def apply(fields: (String, Any)*): Unit = println(line(fields: _*))
}
