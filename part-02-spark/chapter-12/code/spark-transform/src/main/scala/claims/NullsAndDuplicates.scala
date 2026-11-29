package claims

import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._

/** Null handling and three kinds of deduplication. */
object NullsAndDuplicates {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("nulls-and-duplicates")
    import spark.implicits._
    val rows = Seq(
      ("C1", 1, Some("M1"), Some(100.0), "2026-03-01 10:00"),
      ("C1", 1, Some("M1"), Some(100.0), "2026-03-01 10:00"),   // an exact copy
      ("C1", 1, Some("M1"), Some(105.0), "2026-03-02 09:00"),   // same key, corrected later
      ("C2", 1, None,       Some(50.0),  "2026-03-01 11:00"),
      ("C3", 1, Some("M3"), None,        "2026-03-01 12:00"),
      ("C4", 1, Some("M4"), Some(0.0),   "2026-03-01 13:00"))
      .toDF("claim_id", "version", "member_id", "amount", "received").withColumn("received", to_timestamp($"received"))
    rows.show()

    // Null handling functions
    rows.select($"claim_id",
        coalesce($"member_id", lit("UNKNOWN")).as("coalesce"),
        expr("nvl(amount, 0)").as("nvl"),
        nullif($"amount", lit(0.0)).as("nullif_0"),                       // 0 -> null: e.g. before dividing
        (lit(1000.0) / nullif($"amount", lit(0.0))).as("1000 / amount"),
        $"member_id".isNull.as("no_member"))
      .dropDuplicates("claim_id").orderBy("claim_id").show()

    // Nulls in sorting and grouping
    rows.select("claim_id", "amount").distinct().orderBy($"amount".asc_nulls_first).show()
    rows.groupBy("member_id").count().orderBy($"member_id".asc_nulls_last).show()

    // Deduplication, three ways
    println(s"rows: ${rows.count()}")
    println(s"distinct():                         ${rows.distinct().count()}  (removes only rows equal in EVERY column)")
    println(s"dropDuplicates(claim_id, version):  ${rows.dropDuplicates("claim_id", "version").count()}  (one row per key, but WHICH one is not defined)")
    val newest = Window.partitionBy("claim_id", "version").orderBy($"received".desc)
    val kept = rows.withColumn("rn", row_number().over(newest)).filter($"rn" === 1).drop("rn")
    println(s"window, newest per key:             ${kept.count()}  (one row per key, the one YOU chose)")
    kept.orderBy("claim_id").show()
    spark.stop()
  }
}
