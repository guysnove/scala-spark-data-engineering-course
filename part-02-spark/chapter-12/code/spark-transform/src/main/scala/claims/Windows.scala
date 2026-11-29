package claims

import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._

/** Window functions: calculations across related rows, without collapsing them like groupBy does. */
object Windows {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("windows")
    val a = spark.read.option("header", "true").csv("data/claims_a").transform(Transforms.fromSystemA)
      .filter(col("claim_id").isin("C00000001", "C00000003", "C00000005", "C00000011", "C00000097"))
      .select("claim_id", "version", "member_id", "amount", "status", "updated_at").cache()

    val byClaim = Window.partitionBy("claim_id").orderBy("version")         // a window specification
    a.withColumn("row_number", row_number().over(byClaim))
      .withColumn("previous_amount", lag("amount", 1).over(byClaim))
      .withColumn("change", col("amount") - lag("amount", 1).over(byClaim))
      .withColumn("next_status", lead("status", 1).over(byClaim))
      .withColumn("versions", count(lit(1)).over(Window.partitionBy("claim_id")))
      .orderBy("claim_id", "version").show()

    // rank vs dense_rank vs row_number when values tie
    val scores = spark.createDataFrame(Seq(("A", 90), ("B", 85), ("C", 85), ("D", 70))).toDF("provider", "score")
    val byScore = Window.orderBy(col("score").desc)
    scores.select(col("provider"), col("score"), row_number().over(byScore).as("row_number"),
                  rank().over(byScore).as("rank"), dense_rank().over(byScore).as("dense_rank")).show()

    // Cumulative and moving aggregations: per member, in date order
    val all = spark.read.option("header", "true").csv("data/claims_a").transform(Transforms.fromSystemA)
      .filter(col("member_id") === "M000008" && col("version") === 1)
    val byMemberDate = Window.partitionBy("member_id").orderBy("service_date", "claim_id")
    all.select(col("member_id"), col("claim_id"), col("service_date"), col("amount"),
        sum("amount").over(byMemberDate.rowsBetween(Window.unboundedPreceding, Window.currentRow)).as("running_total"),
        round(avg("amount").over(byMemberDate.rowsBetween(-2, Window.currentRow)), 2).as("moving_avg_3"))
      .orderBy("service_date", "claim_id").show(8)

    // The latest record per key: row_number over (key, newest first), keep 1
    val newestFirst = Window.partitionBy("claim_id").orderBy(col("version").desc, col("updated_at").desc)
    a.withColumn("rn", row_number().over(newestFirst)).filter(col("rn") === 1).drop("rn").orderBy("claim_id").show()
    spark.stop()
  }
}
