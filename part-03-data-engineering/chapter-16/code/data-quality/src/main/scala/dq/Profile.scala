package dq

import org.apache.spark.sql.functions._

/** Profiling: measure a batch before writing rules. Nulls, distinct values, ranges, and how many values match the expected format. */
object Profile {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("profile", delta = false)
    val df = spark.read.option("primitivesAsString", "true").json("data/incoming/claims_2026-11-02")
    val n = df.count()
    println(f"rows: $n%,d")
    import spark.implicits._
    df.columns.toSeq.map { c =>
      val r = df.agg(count(when(col(c).isNull || trim(col(c)) === "", 1)).as("nulls"), countDistinct(col(c)).as("distinct"), min(col(c)).as("min"), max(col(c)).as("max")).first()
      (c, r.getLong(0), f"${r.getLong(0) * 100.0 / n}%.2f", r.getLong(1), String.valueOf(r.get(2)).take(19), String.valueOf(r.get(3)).take(19))
    }.toDF("column", "nulls", "null_pct", "distinct", "min (as text)", "max (as text)").show(false)
    println("-- values per status, and diagnosis codes that don't look like DX-AAA-00")
    df.groupBy("status").count().orderBy(desc("count")).show(false)
    df.filter(!col("diagnosis_code").rlike("^DX-[A-Z]{3}-[0-9]{2}$")).groupBy("diagnosis_code").count().show(false)
    println("-- numbers as text: do they all convert?")
    df.select(Seq("billed", "allowed", "paid").map(c => count(when(col(c).isNotNull && expr(s"try_cast($c AS DECIMAL(12,2))").isNull, 1)).as(s"${c}_not_numeric")): _*).show()
    spark.stop()
  }
}
