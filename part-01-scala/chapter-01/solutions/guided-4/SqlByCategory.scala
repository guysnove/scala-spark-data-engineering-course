package retail

import org.apache.spark.sql.SparkSession

// Guided exercise 4 (solution): revenue by category on 9 November, from the clean silver table.
object SqlByCategory {
  def main(args: Array[String]): Unit = {
    val data = args.headOption.getOrElse("data")
    val spark = SparkSession.builder().appName("SQL by category").master("local[*]")
      .config("spark.sql.extensions", "io.delta.sql.DeltaSparkSessionExtension")
      .config("spark.sql.catalog.spark_catalog", "org.apache.spark.sql.delta.catalog.DeltaCatalog")
      .getOrCreate()
    spark.read.format("delta").load(s"$data/lake/silver/sales").createOrReplaceTempView("sales")
    spark.read.option("header", "true").csv(s"$data/products.csv").createOrReplaceTempView("products")
    spark.sql("""
      SELECT p.category, COUNT(*) AS sales, SUM(s.quantity) AS items, ROUND(SUM(s.amount), 2) AS revenue
      FROM sales s JOIN products p ON p.product_id = s.product_id
      WHERE to_date(s.sold_at) = DATE'2026-11-09'
      GROUP BY p.category ORDER BY revenue DESC
    """).show()
    spark.stop()
  }
}
