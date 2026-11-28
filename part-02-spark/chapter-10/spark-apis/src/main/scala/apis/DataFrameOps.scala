package apis

import org.apache.spark.sql.functions._

/** Everyday DataFrame transformations, on a small sample so the results fit on screen. */
object DataFrameOps {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("dataframe-ops")
    import spark.implicits._
    val sales = spark.read.option("header", "true").schema(Common.SalesSchema).csv("data/sales")
      .filter($"id" < "S00000008")                                       // 8 rows: S00000000 .. S00000007

    sales.select($"id", $"store", $"quantity" * $"price" as "revenue").show()
    sales.selectExpr("id", "quantity * price AS revenue", "upper(product) AS product").show(3)
    sales.withColumn("kind", when($"quantity" < 0, "return").otherwise("sale"))
      .withColumnRenamed("store", "shop").drop("date", "product").show(4)
    sales.select("store").distinct().orderBy("store").show()
    val withNulls = Seq(("ST01", Some(3)), ("ST02", None), ("ST01", Some(3))).toDF("store", "quantity")
    withNulls.show()
    withNulls.na.fill(0).dropDuplicates().orderBy("store").show()
    sales.limit(2).union(sales.limit(1)).select("id").show()
    spark.stop()
  }
}
