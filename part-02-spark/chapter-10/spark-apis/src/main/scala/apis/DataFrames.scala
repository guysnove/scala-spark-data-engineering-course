package apis

import org.apache.spark.sql.Row
import org.apache.spark.sql.functions._
import org.apache.spark.sql.types._

/** DataFrames: distributed tables of Rows, with a schema of named, typed columns. */
object DataFrames {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("dataframes")

    // A schema, written out as a StructType (the same as the DDL string "store STRING, region STRING, city STRING")
    val storeSchema = StructType(Seq(
      StructField("store", StringType, nullable = false),
      StructField("region", StringType),
      StructField("city", StringType)))
    val stores = spark.read.option("header", "true").schema(storeSchema).csv("data/stores")
    val sales  = spark.read.option("header", "true").schema(Common.SalesSchema).csv("data/sales")
    sales.printSchema()

    // Rows: generic, untyped records. Fields by position or by name.
    val r: Row = sales.first()
    println(s"first Row: $r")
    println(s"  r.getString(2) = ${r.getString(2)}, r.getAs[Int](\"quantity\") = ${r.getAs[Int]("quantity")}, r.schema(5) = ${r.schema(5)}")

    // Columns and expressions
    val revenue = col("quantity") * col("price")
    println(s"a Column is an expression, not data: $revenue")

    // Transformations
    val report = sales
      .filter(col("quantity") > 0)
      .withColumn("revenue", revenue)
      .withColumn("month", month(col("date")))
      .join(stores, "store")
      .groupBy("region")
      .agg(sum("revenue").cast("decimal(14,2)").as("revenue"), countDistinct("store").as("stores"), max("date").as("last_sale"))
      .orderBy(desc("revenue"))
    report.printSchema()

    // Actions
    report.show()
    println(s"count = ${report.count()}, collect().head = ${report.collect().head}, take(1) = ${report.take(1).mkString}")

    // Spark SQL data types, inferred from Scala values
    import spark.implicits._
    val typed = Seq((1, 2L, 3.5, BigDecimal("4.20"), "text", true, java.sql.Date.valueOf("2026-11-28"),
                     java.sql.Timestamp.valueOf("2026-11-28 10:30:00"), Seq(1, 2), Map("a" -> 1)))
      .toDF("int", "long", "double", "decimal", "string", "boolean", "date", "timestamp", "array", "map")
    typed.printSchema()

    // A mistake in a column name is found only when Spark analyses the plan, at run time:
    try sales.select("quantiti").show()
    catch { case e: org.apache.spark.sql.AnalysisException => println(s"AnalysisException: ${e.getMessage.split("\n").head.take(150)}") }
    spark.stop()
  }
}
