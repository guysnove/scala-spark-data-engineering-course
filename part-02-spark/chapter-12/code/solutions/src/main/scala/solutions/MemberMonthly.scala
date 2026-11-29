package solutions

import claims.Common
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._

/** Independent B: each member's monthly total, running total for the year, and change from the previous month. */
object MemberMonthly {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("member-monthly")
    val monthly = Data.current(spark).filter(col("status") =!= "VOID")
      .groupBy(col("member_id"), month(col("service_date")).as("month")).agg(sum("amount").as("total"))
    val byMember = Window.partitionBy("member_id").orderBy("month")
    monthly.withColumn("running_total", sum("total").over(byMember.rowsBetween(Window.unboundedPreceding, Window.currentRow)))
      .withColumn("vs_previous_month", col("total") - lag("total", 1).over(byMember))
      .filter(col("member_id") === "M000008").orderBy("month").show(12)
    spark.stop()
  }
}
