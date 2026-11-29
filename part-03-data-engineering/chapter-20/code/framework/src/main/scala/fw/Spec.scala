package fw

import com.fasterxml.jackson.databind.{JsonNode, ObjectMapper}
import scala.jdk.CollectionConverters._

/** The pipeline specification: what to load, how to map, validate and transform it, and where to write it.
  * Plain case classes, read from JSON. Nothing here touches Spark, so it is cheap to load, validate and test. */
case class MapCol(target: String, dataType: String, expr: String)
case class Rule(name: String, expr: String, severity: String)                  // severity: error (quarantine) | warn
case class Step(kind: String, args: Map[String, String])                      // a transformation module and its arguments
case class Source(kind: String, options: Map[String, String])                 // csv | json | jdbc | sql | delta
case class Target(table: String, mode: String, keys: Seq[String], partitionBy: Option[String])  // append | overwrite | merge
case class Dataset(name: String, dependsOn: Seq[String], source: Source, mapping: Seq[MapCol], rules: Seq[Rule],
                   transforms: Seq[Step], target: Target, description: String)
case class PipelineSpec(name: String, owner: String, datasets: Seq[Dataset]) {
  def dataset(n: String): Dataset = datasets.find(_.name == n).getOrElse(sys.error(s"unknown dataset $n"))
}

object Spec {
  private val om = new ObjectMapper()
  private def str(n: JsonNode, k: String) = Option(n.get(k)).filterNot(_.isNull).map(_.asText)
  private def strs(n: JsonNode, k: String) = Option(n.get(k)).toSeq.flatMap(_.elements().asScala.map(_.asText))
  private def fields(n: JsonNode) = n.fields().asScala.map(e => e.getKey -> (if (e.getValue.isArray) e.getValue.elements().asScala.map(_.asText).mkString(",") else e.getValue.asText)).toMap
  private def obj(n: JsonNode, k: String) = Option(n.get(k)).map(_.fields().asScala.map(e => e.getKey -> e.getValue.asText).toMap).getOrElse(Map.empty[String, String])

  def load(path: String): PipelineSpec = parse(om.readTree(new java.io.File(path)))

  def parse(j: JsonNode): PipelineSpec = PipelineSpec(str(j, "pipeline").getOrElse(""), str(j, "owner").getOrElse(""),
    j.get("datasets").elements().asScala.map { d =>
      val src = d.get("source"); val tgt = d.get("target")
      Dataset(str(d, "name").getOrElse(""), strs(d, "depends_on"),
        Source(str(src, "type").getOrElse(""), fields(src) - "type"),
        Option(d.get("mapping")).toSeq.flatMap(_.elements().asScala).map(m => MapCol(str(m, "target").getOrElse(""), str(m, "type").getOrElse("string"), str(m, "expr").getOrElse(""))),
        Option(d.get("rules")).toSeq.flatMap(_.elements().asScala).map(r => Rule(str(r, "name").getOrElse(""), str(r, "expr").getOrElse(""), str(r, "severity").getOrElse("error"))),
        Option(d.get("transforms")).toSeq.flatMap(_.elements().asScala).map(t => Step(str(t, "type").getOrElse(""), fields(t) - "type")),
        Target(str(tgt, "table").getOrElse(""), str(tgt, "mode").getOrElse("append"), strs(tgt, "keys"), str(tgt, "partition_by")),
        str(d, "description").getOrElse(""))
    }.toSeq)
}
