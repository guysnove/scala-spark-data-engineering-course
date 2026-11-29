package solutions

import org.apache.spark.sql.functions._

/** Independent A: customers without an email go to their own output, with a reason. */
object EmailCheck {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("email-check")
    val schema = "customer_id STRING, name STRING, email STRING, address STRUCT<city: STRING, postcode: STRING>, tags ARRAY<STRING>, since DATE, _corrupt_record STRING"
    val all = spark.read.schema(schema).json(s"${Common.Src}/customers").cache()
    val readable = all.filter(col("_corrupt_record").isNull).drop("_corrupt_record")
    val noEmail = readable.filter(col("email").isNull || trim(col("email")) === "").withColumn("_reason", lit("missing email"))
    val ok = readable.filter(col("email").isNotNull && trim(col("email")) =!= "")
    noEmail.write.mode("overwrite").json("out/no_email"); ok.write.mode("overwrite").parquet("out/customers_ok")
    println(s"read ${all.count()}, unreadable ${all.count() - readable.count()}, missing email ${noEmail.count()}, ok ${ok.count()}")
    noEmail.select("customer_id", "name", "_reason").show(3)
    spark.stop()
  }
}
