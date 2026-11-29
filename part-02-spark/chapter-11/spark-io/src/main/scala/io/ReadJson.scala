package io

import org.apache.spark.sql.functions._

/** JSON: nested objects become structs, arrays become arrays. */
object ReadJson {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("read-json")
    val customers = spark.read.json("sources/customers").cache()          // JSON Lines: one object per line; schema inferred
    // cache(): Spark refuses queries that use ONLY the corrupt-record column on raw files; cached results are fine
    customers.printSchema()
    println(s"rows: ${customers.count()}, corrupt: ${customers.filter(col("_corrupt_record").isNotNull).count()}")

    val good = customers.filter(col("_corrupt_record").isNull).drop("_corrupt_record")
    good.select(col("customer_id"), col("address.city").as("city"), col("email"), size(col("tags")).as("n_tags")).show(4)
    good.select(col("customer_id"), explode(col("tags")).as("tag")).groupBy("tag").count().show()
    println(s"customers with no email (null): ${good.filter(col("email").isNull).count()}")
    good.groupBy(col("address.city").as("city")).count().orderBy("city").show()
    spark.stop()
  }
}
