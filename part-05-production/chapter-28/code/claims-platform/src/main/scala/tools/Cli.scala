package tools

import scala.sys.process._

/** Operations tools for the platform, in Scala: they call the Databricks and Azure CLIs (already signed in by
  * ops/env.sh, or by CI's environment secrets) and read their JSON output with ujson. Run them with ops/tool.sh.
  * They run on the workstation or in CI, never on a cluster; the pipeline JAR doesn't use them. */
object Cli {
  /** Runs a command from /tmp (not from the bundle folder, where the Databricks CLI would load databricks.yml). */
  def run(cmd: String*): String = {
    val out = new StringBuilder; val err = new StringBuilder
    val code = Process(cmd, new java.io.File("/tmp")).!(ProcessLogger(l => out.append(l).append('\n'), l => err.append(l).append('\n')))
    if (code != 0) throw new RuntimeException(s"${cmd.take(3).mkString(" ")} … failed ($code): ${err.toString.linesIterator.filterNot(_.contains("aitools")).mkString(" ").take(400)}")
    out.toString
  }
  def json(cmd: String*): ujson.Value = ujson.read(run(cmd: _*))
  def databricks(args: String*): ujson.Value = json(("databricks" +: args :+ "-o" :+ "json"): _*)

  /** Application id -> readable name, from ops/roles.txt (the pipeline principals by their identity names). */
  def names(rolesFile: String = "ops/roles.txt"): Map[String, String] =
    scala.io.Source.fromFile(rolesFile).getLines().filter(l => l.contains("=") && !l.startsWith("#")).map(_.split("=", 2)).map { a =>
      val n = a(0) match { case "claims-pipeline@dev" | "claims-pipeline@qa" => "claims-cicd-nonprod"; case "claims-pipeline@prod" => "claims-cicd-prod"; case o => o }
      a(1).trim -> n
    }.toMap

  /** Prints rows as a table with a header and a dashed line, columns padded to their widest value. */
  def table(header: Seq[String], rows: Seq[Seq[String]]): String = {
    val w = header.indices.map(i => (header(i) +: rows.map(_(i))).map(_.length).max)
    def line(r: Seq[String]) = r.indices.map(i => r(i).padTo(w(i), ' ')).mkString("  ").replaceAll("\\s+$", "")
    (line(header) +: line(w.map("-" * _)) +: rows.map(line)).mkString("\n")
  }
}
