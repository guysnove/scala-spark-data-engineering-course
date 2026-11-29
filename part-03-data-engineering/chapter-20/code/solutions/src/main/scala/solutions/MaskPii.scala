package solutions

import fw.{RunContext, Transform}
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._

/** Guided 4: extend the framework without changing it. A custom transformation module, named by its class in the spec:
  *   { "type": "solutions.MaskPii", "columns": "customer" }
  * Replaces each listed column with a salted SHA-256 hash: joinable, but not readable. The salt is a secret. */
class MaskPii extends Transform {
  def apply(spark: SparkSession, ctx: RunContext, df: DataFrame, args: Map[String, String]): DataFrame = {
    val salt = ctx.env.resolve("${secret:DB_PASSWORD}")          // demo: reuse a secret we already have; use a dedicated one in practice
    args("columns").split(",").map(_.trim).foldLeft(df)((d, c) => d.withColumn(c, sha2(concat(lit(salt), col(c)), 256)))
  }
}
