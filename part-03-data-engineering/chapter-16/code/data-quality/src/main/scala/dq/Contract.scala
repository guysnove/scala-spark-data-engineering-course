package dq

import com.fasterxml.jackson.databind.{JsonNode, ObjectMapper}
import scala.jdk.CollectionConverters._

case class Field(name: String, dataType: String, required: Boolean, pattern: Option[String], allowed: Seq[String], min: Option[Double], references: Option[String])
case class RowRule(name: String, dimension: String, severity: String, expr: String)
case class Check(name: String, dimension: String, metric: String, warnBelow: Option[Double], failBelow: Option[Double], warnAbove: Option[Double], failAbove: Option[Double])

/** A data contract: what the producer promises (schema, rules, quality levels) and who depends on it. Read from a JSON file. */
case class Contract(name: String, version: String, owner: String, primaryKey: Seq[String], fields: Seq[Field], rules: Seq[RowRule], checks: Seq[Check])

object Contract {
  def load(path: String): Contract = {
    val j = new ObjectMapper().readTree(new java.io.File(path))
    def s(n: JsonNode, k: String) = Option(n.get(k)).map(_.asText)
    def d(n: JsonNode, k: String) = Option(n.get(k)).map(_.asDouble)
    def arr(n: JsonNode, k: String) = Option(n.get(k)).toSeq.flatMap(_.elements().asScala.map(_.asText))
    Contract(j.get("name").asText, j.get("version").asText, j.get("owner").asText, arr(j, "primary_key"),
      j.get("fields").elements().asScala.map(f => Field(f.get("name").asText, f.get("type").asText, f.get("required").asBoolean, s(f, "pattern"), arr(f, "allowed"), d(f, "min"), s(f, "references"))).toSeq,
      Option(j.get("rules")).toSeq.flatMap(_.elements().asScala).map(r => RowRule(r.get("name").asText, r.get("dimension").asText, r.get("severity").asText, r.get("expr").asText)),
      Option(j.get("checks")).toSeq.flatMap(_.elements().asScala).map(c => Check(c.get("name").asText, c.get("dimension").asText, c.get("metric").asText,
        d(c, "warn_below"), d(c, "fail_below"), d(c, "warn_above"), d(c, "fail_above"))))
  }

  /** Can consumers written against `old` keep working with `next`? Returns (compatible, reasons). */
  def compatibility(old: Contract, next: Contract): (Boolean, Seq[String]) = {
    val o = old.fields.map(f => f.name -> f).toMap; val n = next.fields.map(f => f.name -> f).toMap
    val breaking = old.fields.flatMap { f => n.get(f.name) match {
      case None => Some(s"BREAKING: field ${f.name} removed or renamed")
      case Some(g) if g.dataType != f.dataType => Some(s"BREAKING: ${f.name} type ${f.dataType} -> ${g.dataType}")
      case Some(g) if g.allowed.nonEmpty && (g.allowed.toSet -- f.allowed.toSet).nonEmpty && f.allowed.nonEmpty => Some(s"BREAKING: ${f.name} allows new values ${(g.allowed.toSet -- f.allowed.toSet).mkString(",")}")
      case _ => None } }
    val added = next.fields.filterNot(f => o.contains(f.name)).map(f => if (f.required) s"BREAKING: new REQUIRED field ${f.name}" else s"ok: new optional field ${f.name}")
    val all = breaking ++ added
    (!all.exists(_.startsWith("BREAKING")), all)
  }
}
