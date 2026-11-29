package solutions

import claims.Common
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._

/** Guided 4: the top 3 providers by PAID amount in each specialty (ties share a rank). */
object TopProviders {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("top-providers")
    val providers = spark.read.option("header", "true").csv(s"${Data.Dir}/providers")
    val paid = Data.current(spark).filter(col("status") === "PAID")
      .groupBy("provider_id").agg(sum("amount").as("paid"))
      .join(providers, "provider_id")
    val bySpecialty = Window.partitionBy("specialty").orderBy(col("paid").desc)
    paid.withColumn("rank", dense_rank().over(bySpecialty)).filter(col("rank") <= 3)
      .select("specialty", "rank", "provider_id", "name", "paid").orderBy("specialty", "rank", "provider_id").show(20, truncate = false)
    spark.stop()
  }
}
