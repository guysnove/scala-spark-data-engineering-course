package fw

import com.fasterxml.jackson.databind.ObjectMapper
import scala.jdk.CollectionConverters._

/** Environment configuration (dev, test, prod…): the same pipeline spec runs everywhere; only this file changes.
  * Placeholders in the spec:  ${env:name} an environment setting   ${db:silver} a database name with the
  * environment's prefix   ${secret:NAME} a secret, read from the process environment, never from a file in git. */
case class Env(name: String, settings: Map[String, String], dbPrefix: String) {
  def db(name: String): String = dbPrefix + name
  def table(t: String): String = t.split("\\.") match { case Array(d, n) => s"${db(d)}.$n"; case _ => t }

  def resolve(s: String, secrets: Boolean = true): String = """\$\{(env|db|secret):([A-Za-z0-9_]+)\}""".r.replaceAllIn(s, m => java.util.regex.Matcher.quoteReplacement(m.group(1) match {
    case "env" => settings.getOrElse(m.group(2), throw new IllegalArgumentException(s"environment '$name' has no setting '${m.group(2)}'"))
    case "db" => db(m.group(2))
    case "secret" if !secrets => "***"
    case "secret" => sys.env.getOrElse(m.group(2), throw new IllegalArgumentException(s"secret ${m.group(2)} is not set (load it from your secret store into the environment)"))
  }))
}

object Env {
  def load(path: String): Env = {
    val j = new ObjectMapper().readTree(new java.io.File(path))
    Env(j.get("name").asText, j.get("settings").fields().asScala.map(e => e.getKey -> e.getValue.asText).toMap, Option(j.get("database_prefix")).map(_.asText).getOrElse(""))
  }
  /** For logs: show a secret's first and last two characters only. */
  def mask(s: String): String = if (s.length <= 4) "****" else s.take(2) + "*" * (s.length - 4) + s.takeRight(2)
}
