package etl.steps

import etl._
import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

/** Silver reference data: small, complete files, so a full refresh is simplest. One class, configured per table. */
class SilverReference extends Step {
  def run(spark: SparkSession, ctx: StepContext): StepResult = {
    val path = s"${ctx.pipeline.landing}/${ctx.param("path")}"
    val df = spark.read.option("header", "true").option("inferSchema", "true").format(ctx.param("format")).load(path)
    val key = ctx.param("key")
    val dups = df.count() - df.dropDuplicates(key).count()
    if (dups > 0) throw new IllegalStateException(s"$path: $dups duplicate values of $key")
    val n = Writers.overwrite(Audit.add(df, ctx, path), ctx.conf.target)
    StepResult(df.count(), n)
  }
}
