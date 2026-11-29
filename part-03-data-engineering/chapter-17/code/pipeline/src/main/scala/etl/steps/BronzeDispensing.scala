package etl.steps

import etl._
import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

/** Bronze: the day's file exactly as delivered (every column as text), plus audit columns. One partition per batch date,
  * replaced as a whole, so loading the same day again replaces it instead of adding to it. */
class BronzeDispensing extends Step {
  def run(spark: SparkSession, ctx: StepContext): StepResult = {
    val path = s"${ctx.pipeline.landing}/${ctx.param("path")}"
    if (!new java.io.File(path).exists()) throw new java.io.FileNotFoundException(s"no file for ${ctx.batchDate}: $path")
    val raw = spark.read.option("header", "true").csv(path)          // no inferSchema: keep the text exactly as sent
    val out = Audit.add(raw, ctx, path)
    val n = Writers.replacePartitions(out, ctx.conf.target, "_batch_date", Seq(ctx.batchDate))
    StepResult(raw.count(), n, note = new java.io.File(path).getName)
  }
}
