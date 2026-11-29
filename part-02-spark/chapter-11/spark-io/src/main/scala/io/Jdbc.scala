package io

import org.apache.spark.sql.functions._
import java.sql.DriverManager

/** Reading and writing a relational database over JDBC. */
object Jdbc {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("jdbc")
    val props = new java.util.Properties(); props.put("user", "sa"); props.put("password", "")   // demo DB; real ones: from config/secrets

    // 1. Read a whole table: one partition, one connection
    val products = spark.read.jdbc(Common.H2, "products", props)
    products.printSchema()
    println(s"products: ${products.count()} rows in ${products.rdd.getNumPartitions} partition(s)")

    // 2. Read in parallel: Spark splits the id range into 4 queries
    val parallel = spark.read.jdbc(Common.H2, "products", "id", 1L, 250L, 4, props)
    println(s"partitioned read: ${parallel.rdd.getNumPartitions} partitions, rows per partition: ${parallel.rdd.glom().map(_.length).collect().mkString(", ")}")

    // 3. Filters and column selection are pushed down into the SQL query
    val toys = products.filter(col("category") === "Toys" && col("list_price") > 50).select("product_id", "list_price")
    println(toys.queryExecution.executedPlan.toString.split("\n").filter(_.contains("Scan")).map(_.replaceAll(".*(PushedFilters: \\[[^\\]]*\\]).*(ReadSchema: [^ ]*).*", "Scan JDBC: $1, $2")).mkString)
    println(s"toys over 50: ${toys.count()}")

    // 4. A query instead of a table
    val byCat = spark.read.format("jdbc").option("url", Common.H2).option("user", "sa").option("password", "")
      .option("query", "SELECT category, COUNT(*) AS n, AVG(list_price) AS avg_price FROM products GROUP BY category").load()
    byCat.orderBy("CATEGORY").show()

    // 5. Write a DataFrame to a new table, then check it with plain JDBC
    byCat.write.mode("overwrite").jdbc(Common.H2, "category_summary", props)
    val conn = DriverManager.getConnection(Common.H2, "sa", ""); val rs = conn.createStatement().executeQuery("SELECT COUNT(*) FROM category_summary")
    rs.next(); println(s"category_summary in the database: ${rs.getInt(1)} rows"); conn.close()
    spark.stop()
  }
}
