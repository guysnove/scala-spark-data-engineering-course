package claims

import org.apache.spark.sql.functions._

/** Grouping and aggregation on 1.2 million claim versions. */
object Aggregations {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("aggregations")
    val claims = spark.read.option("header", "true").csv("data/claims_a").transform(Transforms.fromSystemA).cache()
    println(f"rows: ${claims.count()}%,d")

    claims.groupBy("status").agg(
        count(lit(1)).as("rows"), countDistinct("claim_id").as("claims"),
        sum("amount").as("total"), round(avg("amount"), 2).as("avg"), min("amount").as("min"), max("amount").as("max"),
        count_if(col("amount") < 0).as("negative"))
      .orderBy("status").show()

    // Several grouping levels at once: rollup adds subtotals (null = "all")
    claims.groupBy(month(col("service_date")).as("month"), col("status")).agg(count(lit(1)).as("rows"))
      .filter(col("month") <= 2).orderBy(col("month").asc_nulls_last, col("status")).show(12)
    claims.rollup(month(col("service_date")).as("month"), col("status")).agg(count(lit(1)).as("rows"))
      .filter(col("month").isNull || col("month") === 1).orderBy(col("month").asc_nulls_last, col("status").asc_nulls_last).show(12)

    // pivot: one column per status
    claims.groupBy(quarter(col("service_date")).as("quarter")).pivot("status", Seq("SUBMITTED", "ADJUDICATED", "PAID", "VOID"))
      .agg(count(lit(1))).orderBy("quarter").show()

    println(f"approx_count_distinct(member_id) = ${claims.agg(approx_count_distinct("member_id")).first().getLong(0)}%,d (exact: ${claims.select("member_id").distinct().count()}%,d)")
    spark.stop()
  }
}
