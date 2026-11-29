package io

import org.apache.spark.sql.functions._

/** Null means "unknown". It behaves differently from every other value. */
object NullValues {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("null-values")
    import spark.implicits._
    val df = Seq(("O1", Some(5), Some("Leeds")), ("O2", None, Some("Leeds")), ("O3", Some(2), None), ("O4", None, None))
      .toDF("order_id", "quantity", "city")
    df.show()
    df.select(col("order_id"), (col("quantity") > 3).as("qty > 3"), (col("quantity") + 1).as("qty + 1"),
              (col("city") === lit(null)).as("city = null"), col("city").isNull.as("city IS NULL"),
              (col("city") <=> lit(null)).as("city <=> null")).show()
    println(s"count(*) = ${df.count()}, count(quantity) = ${df.agg(count("quantity")).first().getLong(0)}, " +
            s"sum = ${df.agg(sum("quantity")).first().getLong(0)}, avg = ${df.agg(avg("quantity")).first().getDouble(0)}")
    println(s"filter(quantity > 3 OR quantity <= 3): ${df.filter(col("quantity") > 3 || col("quantity") <= 3).count()} rows (not 4!)")
    df.na.fill(0, Seq("quantity")).na.fill("unknown", Seq("city")).show()
    println(s"na.drop(): ${df.na.drop().count()} rows;  na.drop(\"all\", Seq(\"quantity\", \"city\")): ${df.na.drop("all", Seq("quantity", "city")).count()} rows")
    df.write.mode("overwrite").option("header", "true").option("nullValue", "NA").csv("out/nulls-csv")
    println("written as CSV with nullValue = NA:")
    new java.io.File("out/nulls-csv").listFiles.filter(_.getName.endsWith(".csv")).sortBy(_.getName)
      .flatMap(f => scala.io.Source.fromFile(f).getLines()).distinct.foreach(l => println(s"  $l"))
    spark.stop()
  }
}
