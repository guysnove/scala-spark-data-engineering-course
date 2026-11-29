package solutions

import claims.Common
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._

/** Independent A: versions whose amount changed by more than 50% from the previous version of the same claim. */
object BigChanges {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("big-changes")
    val a = Data.claimsA(spark).dropDuplicates("claim_id", "version")
    val byClaim = Window.partitionBy("claim_id").orderBy("version")
    val changes = a.withColumn("previous", lag("amount", 1).over(byClaim))
      .withColumn("change_pct", round((col("amount") - col("previous")) / abs(col("previous")) * 100, 1))
      .filter(abs(col("change_pct")) > 50)
    println(f"versions with a change over 50%%: ${changes.count()}%,d")
    changes.select("claim_id", "version", "previous", "amount", "change_pct").orderBy("claim_id").show(5)
    spark.stop()
  }
}
