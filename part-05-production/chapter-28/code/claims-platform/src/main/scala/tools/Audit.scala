package tools

/** ops/tool.sh Audit [--who a,b] [--category c,d] [--denied] [--action x,y] : reads the Databricks audit events that
  * Azure diagnostic settings deliver to the audit storage account (one JSON line per event, one blob per hour) and
  * prints who did what, to which object, with which result. */
object Audit {
  final case class Event(time: String, who: String, category: String, action: String, obj: String, status: String, error: String)

  /** One event line, parsed. Pure, so it is unit-tested (AuditSpec). */
  def parse(line: String, names: Map[String, String]): Event = {
    val e = ujson.read(line); val p = e("properties")
    def inner(k: String) = p.obj.get(k).map(_.str).filter(_.nonEmpty).map(ujson.read(_)).getOrElse(ujson.Obj())
    val email = e.obj.get("identity").map(_.str).filter(_.nonEmpty).map(ujson.read(_)).flatMap(_.obj.get("email")).map(_.str).getOrElse("")
    val resp = inner("response"); val req = inner("requestParams")
    def s(k: String) = req.obj.get(k).map(_.str).filter(_.nonEmpty)
    val obj = Seq("full_name_arg", "securable_full_name", "name", "scope").flatMap(s).headOption.orElse(s("commandText").map(_.take(70))).getOrElse("")
    val msg = resp.obj.get("errorMessage").map(_.str).getOrElse(""); val i = msg.indexOf("does not have ")
    val err = if (i >= 0) "no " + msg.substring(i + 14).split(" to perform")(0).split("\\. ")(0) else msg.take(60)
    Event(e("time").str, names.getOrElse(email, email), e("category").str, p.obj.get("actionName").map(_.str).getOrElse(""),
      (obj + s("key").map("  " + _).getOrElse("")).take(70), resp.obj.get("statusCode").map(_.num.toInt.toString).getOrElse(""), err)
  }

  def main(argv: Array[String]): Unit = {
    def opt(k: String, d: String) = argv.sliding(2).collectFirst { case Array(`k`, v) => v }.getOrElse(d)
    val (who, action) = (opt("--who", "").split(",").filter(_.nonEmpty).toSet, opt("--action", "").split(",").filter(_.nonEmpty).toSet)
    val account = opt("--account", "staudit1a4668"); val names = Cli.names()
    def az(args: String*) = Cli.run(("az" +: args :+ "--account-name" :+ account :+ "--auth-mode" :+ "login" :+ "-o" :+ "json"): _*)
    val dir = java.nio.file.Files.createTempDirectory("audit")
    val lines = for {
      c <- opt("--category", "unitycatalog,databrickssql,secrets").split(",").toSeq
      (b, i) <- ujson.read(az("storage", "blob", "list", "-c", s"insights-logs-$c", "--query", "[].name")).arr.map(_.str).zipWithIndex
      f = dir.resolve(s"$c$i.json").toString
      _ = az("storage", "blob", "download", "-c", s"insights-logs-$c", "-n", b, "-f", f, "--no-progress")
      l <- scala.io.Source.fromFile(f).getLines() if l.trim.nonEmpty
    } yield l
    val rows = lines.map(parse(_, names))
      .filter(e => (who.isEmpty || who(e.who)) && (action.isEmpty || action(e.action)) && (!argv.contains("--denied") || !Set("", "200")(e.status)))
      .sortBy(_.time)
    println(Cli.table(Seq("time (UTC)", "who", "category", "action", "object", "status", "error"),
      rows.map(e => Seq(e.time, e.who, e.category, e.action, e.obj, e.status, e.error))))
    println(s"(${rows.size} of ${lines.size} events)")
  }
}
