package retail

import org.apache.spark.sql.SparkSession

// Chapter 1: Spark speaks SQL too. The same question we asked SQLite, now asked of the clean silver table.
//   runMain retail.SqlDemo data
object SqlDemo {
  def main(args: Array[String]): Unit = {
    val data = args.headOption.getOrElse("data")
    val spark = SparkSession.builder().appName("SQL demo").master("local[*]")
      .config("spark.sql.extensions", "io.delta.sql.DeltaSparkSessionExtension")
      .config("spark.sql.catalog.spark_catalog", "org.apache.spark.sql.delta.catalog.DeltaCatalog")
      .getOrCreate()
    spark.read.format("delta").load(s"$data/lake/silver/sales").createOrReplaceTempView("sales")
    spark.read.option("header", "true").csv(s"$data/stores.csv").createOrReplaceTempView("stores")

    spark.sql("""
      SELECT st.region,
             COUNT(*)                   AS sales,
             ROUND(SUM(sa.amount), 2)   AS revenue
      FROM sales sa
      JOIN stores st ON st.store_id = sa.store_id
      WHERE to_date(sa.sold_at) = DATE'2026-11-09'
      GROUP BY st.region
      ORDER BY revenue DESC
    """).show()
    spark.stop()
  }
}
