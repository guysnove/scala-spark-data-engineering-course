package etl

import com.fasterxml.jackson.databind.{JsonNode, ObjectMapper}
import scala.jdk.CollectionConverters._

/** One step of the pipeline, as declared in conf/pipeline.json. */
case class StepConf(name: String, layer: String, className: String, target: String, depends: Seq[String],
                    params: Map[String, String], lineage: Map[String, String], description: String)
case class PipelineConf(name: String, owner: String, landing: String, steps: Seq[StepConf]) {
  def step(n: String): StepConf = steps.find(_.name == n).getOrElse(sys.error(s"unknown step $n"))
}

object Config {
  def load(path: String = "conf/pipeline.json"): PipelineConf = {
    val j = new ObjectMapper().readTree(new java.io.File(path))
    def map(n: JsonNode, k: String) = Option(n.get(k)).map(_.fields().asScala.map(e => e.getKey -> e.getValue.asText).toMap).getOrElse(Map.empty[String, String])
    PipelineConf(j.get("pipeline").asText, j.get("owner").asText, j.get("landing").asText,
      j.get("steps").elements().asScala.map { s => StepConf(s.get("name").asText, s.get("layer").asText, s.get("class").asText, s.get("target").asText,
        s.get("depends").elements().asScala.map(_.asText).toSeq, map(s, "params"), map(s, "lineage"), Option(s.get("description")).map(_.asText).getOrElse(""))
      }.toSeq)
  }

  /** Order steps so that every step comes after the steps it depends on (Kahn's algorithm). Returns levels: steps in
    * the same level don't depend on each other. Fails on unknown dependencies and on cycles. */
  def levels(steps: Seq[StepConf]): Seq[Seq[String]] = {
    val names = steps.map(_.name).toSet
    for (s <- steps; d <- s.depends if !names(d)) sys.error(s"step ${s.name} depends on unknown step $d")
    var remaining = steps.map(s => s.name -> s.depends.toSet).toMap
    var out = Vector.empty[Seq[String]]
    while (remaining.nonEmpty) {
      val ready = remaining.filter(_._2.isEmpty).keys.toSeq.sorted
      if (ready.isEmpty) sys.error(s"dependency cycle between: ${remaining.keys.toSeq.sorted.mkString(", ")}")
      out :+= ready
      remaining = (remaining -- ready).map { case (k, v) => k -> (v -- ready) }
    }
    out
  }
}
