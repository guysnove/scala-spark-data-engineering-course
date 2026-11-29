package fw

import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._

/** Transformation modules: small, named, configurable DataFrame => DataFrame functions. A spec lists them in order.
  * Extensibility: "type" may also be the class name of your own Transform, loaded at run time. */
trait Transform { def apply(spark: SparkSession, ctx: RunContext, df: DataFrame, args: Map[String, String]): DataFrame }

object Transforms {
  private val builtIn: Map[String, Transform] = Map(
    // keep one row per key: the first by the given order (e.g. the latest version)
    "dedupe" -> ((_, _, df, a) => {
      // "at DESC, id": expr("at DESC") would parse as a column aliased DESC, so read the direction ourselves
      val order = a.getOrElse("order_by", a("keys")).split(",").map(_.trim.split("\\s+")).map {
        case Array(c, d) if d.equalsIgnoreCase("desc") => col(c).desc; case Array(c, _*) => col(c).asc }
      val w = Window.partitionBy(a("keys").split(",").map(k => col(k.trim)).toSeq: _*).orderBy(order.toSeq: _*)
      df.withColumn("_rn", row_number().over(w)).filter(col("_rn") === 1).drop("_rn")
    }),
    "filter" -> ((_, _, df, a) => df.filter(expr(a("condition")))),
    "derive" -> ((_, _, df, a) => df.withColumn(a("column"), expr(a("expr")))),
    "drop" -> ((_, _, df, a) => df.drop(a("columns").split(",").map(_.trim).toSeq: _*)),
    // look up columns from another table: a left join, so no row is lost; a flag says whether a match was found
    "lookup" -> ((spark, ctx, df, a) => {
      val t = spark.table(ctx.env.table(a("table"))).select((a("on") +: a("select").split(",").map(_.trim).toSeq).distinct.map(col): _*).withColumn(a("flag"), lit(true))
      df.join(broadcast(t), Seq(a("on")), "left").withColumn(a("flag"), coalesce(col(a("flag")), lit(false)))
    }))
  val names: Seq[String] = builtIn.keys.toSeq.sorted

  def known(kind: String): Boolean = builtIn.contains(kind) || kind.contains(".") && scala.util.Try(Class.forName(kind)).isSuccess
  def get(kind: String): Transform = builtIn.getOrElse(kind, Class.forName(kind).getDeclaredConstructor().newInstance().asInstanceOf[Transform])
}

/** Schema mapping: source columns to the target schema, as (target, type, SQL expression). try_cast keeps bad values
  * as null (to be caught by the rules) instead of failing the job. */
object Mapping {
  def apply(df: DataFrame, mapping: Seq[MapCol]): DataFrame =
    if (mapping.isEmpty) df
    else df.select(mapping.map(m => expr(if (m.dataType == "string") m.expr else s"try_cast((${m.expr}) AS ${m.dataType})").as(m.target)) ++
      df.columns.filter(_.startsWith("_")).map(col): _*)
}

/** Dynamic processing rules: SQL conditions from the spec. Error rules send rows to quarantine; warnings are counted. */
object Rules {
  def apply(df: DataFrame, rules: Seq[Rule]): (DataFrame, DataFrame) = {
    def failed(sev: String) = array_compact(array(rules.filter(_.severity == sev).map(r => when(!coalesce(expr(r.expr), lit(false)), lit(r.name))): _*)).cast("array<string>")
    val checked = if (rules.isEmpty) df.withColumn("_errors", array().cast("array<string>")).withColumn("_warnings", array().cast("array<string>"))
                  else df.withColumn("_errors", failed("error")).withColumn("_warnings", failed("warn"))
    (checked.filter(size(col("_errors")) === 0).drop("_errors"), checked.filter(size(col("_errors")) > 0))
  }
}
