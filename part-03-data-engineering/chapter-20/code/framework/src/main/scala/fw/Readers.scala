package fw

import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._

/** Reusable readers, one per source type. Each returns the new data since the last successful run (incremental), plus
  * what to record if the run succeeds: the files read, or the new high watermark. Nothing is recorded here. */
case class ReadResult(df: DataFrame, files: Seq[String], watermark: Option[String], note: String)

trait Reader { def read(spark: SparkSession, ctx: RunContext, d: Dataset): ReadResult }

object Readers {
  def forKind(kind: String): Reader = kind match {
    case "csv" | "json" => FileReader
    case "jdbc" => JdbcReader
    case "sql" => SqlReader
    case "delta" => DeltaReader
  }
}

/** Files: read only files not yet in the manifest (ops.fw_files) for this dataset. */
object FileReader extends Reader {
  def read(spark: SparkSession, ctx: RunContext, d: Dataset): ReadResult = {
    val dir = new java.io.File(ctx.env.resolve(d.source.options("path")))
    val pattern = d.source.options.getOrElse("pattern", ".*")
    val all = Option(dir.listFiles()).toSeq.flatten.filter(f => f.isFile && f.getName.matches(pattern)).map(_.getPath).sorted
    val done = Audit.filesDone(spark, ctx, d.name)
    val todo = all.filterNot(done.contains)
    if (todo.isEmpty) return ReadResult(spark.emptyDataFrame, Nil, None, s"no new files in $dir")
    val r = spark.read.option("header", "true").option("mode", "PERMISSIVE")
    val df = (if (d.source.kind == "csv") r.csv(todo: _*) else r.option("primitivesAsString", "true").json(todo: _*))
      .withColumn("_source_file", element_at(split(input_file_name(), "/"), -1))
    ReadResult(df, todo, None, s"${todo.size} new file(s) of ${all.size}")
  }
}

/** A database table over JDBC: rows changed since the stored high watermark. Credentials are secrets. */
object JdbcReader extends Reader {
  def read(spark: SparkSession, ctx: RunContext, d: Dataset): ReadResult = {
    val o = d.source.options; val wcol = o.get("watermark")
    val from = wcol.flatMap(_ => Audit.watermark(spark, ctx, d.name))
    val where = (wcol, from) match { case (Some(c), Some(v)) => s" WHERE $c > TIMESTAMP '$v'"; case _ => "" }
    val df = spark.read.format("jdbc").option("url", ctx.env.resolve(o("url"))).option("user", ctx.env.resolve(o("user")))
      .option("password", ctx.env.resolve(o("password"))).option("query", s"SELECT * FROM ${o("table")}$where").load()
    val to = wcol.flatMap(c => Option(df.agg(max(col(c))).first().get(0)).map(_.toString.take(19)))
    ReadResult(df, Nil, to.orElse(from), s"${o("table")} where ${wcol.getOrElse("-")} > ${from.getOrElse("(start)")}")
  }
}

/** SQL over tables already in the lakehouse (gold built from silver): always a full recompute. */
object SqlReader extends Reader {
  def read(spark: SparkSession, ctx: RunContext, d: Dataset): ReadResult =
    ReadResult(spark.sql(ctx.env.resolve(d.source.options("query"))), Nil, None, "query")
}

object DeltaReader extends Reader {
  def read(spark: SparkSession, ctx: RunContext, d: Dataset): ReadResult =
    ReadResult(spark.table(ctx.env.table(d.source.options("table"))), Nil, None, "table")
}
