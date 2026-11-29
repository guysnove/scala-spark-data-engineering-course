package solutions

import claims.Common
import org.apache.spark.sql.functions._

/** Independent C: normalise status codes with a UDF, then with built-in functions. Compare plans and time. */
object StatusNormalize {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("status-normalize")
    val raw = spark.read.option("header", "true").csv(s"${Data.Dir}/claims_a").select("claim_id", "status").cache()
    raw.count()
    val mapping = Map("SUBMITTED" -> "OPEN", "ADJUDICATED" -> "OPEN", "PAID" -> "CLOSED", "VOID" -> "CLOSED")
    val viaUdf = udf((s: String) => mapping.getOrElse(Option(s).map(_.trim.toUpperCase).getOrElse(""), "UNKNOWN"))
    val lookup = typedLit(mapping)
    val viaBuiltin = coalesce(element_at(lookup, upper(trim(col("status")))), lit("UNKNOWN"))
    val u = raw.withColumn("group", viaUdf(col("status"))); val b = raw.withColumn("group", viaBuiltin)
    println(s"same result: ${u.groupBy("group").count().orderBy("group").collect().toSeq == b.groupBy("group").count().orderBy("group").collect().toSeq}")
    b.groupBy("group").count().orderBy("group").show()
    for (_ <- 1 to 2) {
      Common.time("UDF")(u.filter(col("group") === "CLOSED").count())
      Common.time("built-in")(b.filter(col("group") === "CLOSED").count())
    }
    spark.stop()
  }
}
