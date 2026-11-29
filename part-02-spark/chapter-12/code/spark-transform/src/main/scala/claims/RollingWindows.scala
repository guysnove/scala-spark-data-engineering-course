package claims

import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._

/** Frames by ROWS vs by RANGE: "the last 7 rows" is not "the last 7 days" when some days are missing. */
object RollingWindows {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("rolling-windows")
    import spark.implicits._
    val daily = spark.read.option("header", "true").csv("data/claims_a").transform(Transforms.fromSystemA)
      .filter($"version" === 1 && $"service_date" >= "2026-03-01")       // original submissions since March
      .groupBy("service_date").agg(sum("amount").as("amount"), count(lit(1)).as("claims"))
      .filter(dayofweek($"service_date") =!= 1)                           // pretend nothing is treated on Sundays: gaps in the dates
      .withColumn("day", datediff($"service_date", lit("2026-01-01")))  // a number, so we can use a range frame in days

    val byDate = Window.orderBy("day")                                   // small daily table: one window is fine here
    daily.select($"service_date", $"claims", $"amount",
        count(lit(1)).over(byDate.rowsBetween(-6, 0)).as("rows_in_7_rows"),
        count(lit(1)).over(byDate.rangeBetween(-6, 0)).as("days_in_7_days"),
        round(sum("amount").over(byDate.rowsBetween(-6, 0)), 2).as("sum_last_7_rows"),
        round(sum("amount").over(byDate.rangeBetween(-6, 0)), 2).as("sum_last_7_days"))
      .orderBy("service_date").show(12)
    spark.stop()
  }
}
