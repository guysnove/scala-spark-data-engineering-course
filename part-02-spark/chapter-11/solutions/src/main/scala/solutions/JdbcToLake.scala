package solutions

import java.io.File

/** Guided 4: read the products table in 4 parallel JDBC queries, write it to the lake partitioned by category. */
object JdbcToLake {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("jdbc-to-lake")
    val props = new java.util.Properties(); props.put("user", "sa"); props.put("password", "")
    val products = spark.read.jdbc(Common.H2, "products", "id", 1L, 250L, 4, props)
    println(s"read ${products.count()} products in ${products.rdd.getNumPartitions} partitions")
    products.write.mode("overwrite").partitionBy("CATEGORY").parquet("out/lake/products")
    for (d <- new File("out/lake/products").listFiles.filter(_.isDirectory).sortBy(_.getName))
      println(f"${d.getName}%-18s ${Common.files(d.getPath).size} file(s), ${spark.read.parquet(d.getPath).count()} rows")
    spark.stop()
  }
}
