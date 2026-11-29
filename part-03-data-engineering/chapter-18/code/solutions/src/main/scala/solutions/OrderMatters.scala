package solutions

import cdc._
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._

/** Independent A: event ordering. "Last row delivered wins" vs "highest lsn wins", on the 3 and 4 Nov files. */
object OrderMatters {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("order-matters")
    val ev = spark.read.option("primitivesAsString", "true").json("data/cdc/day=2026-11-03", "data/cdc/day=2026-11-04")   // read in delivery order
      .withColumn("file_row", monotonically_increasing_id())                     // the order rows happen to have in the files
    val naive = ev.withColumn("rn", row_number().over(Window.partitionBy("claim_id").orderBy(desc("file_row")))).filter("rn = 1")
    val byLsn = ev.withColumn("rn", row_number().over(Window.partitionBy("claim_id").orderBy(col("lsn").cast("long").desc))).filter("rn = 1")
    val differ = naive.select("claim_id", "status").exceptAll(byLsn.select("claim_id", "status")).count()
    println(f"claims seen in the 3 and 4 Nov files: ${byLsn.count()}%,d; status differs between 'last in file' and 'highest lsn': $differ%,d")
    spark.stop()
  }
}
