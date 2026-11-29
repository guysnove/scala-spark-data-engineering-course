package io

import org.apache.spark.sql.functions._
import java.nio.file.{Files, Paths}
import java.sql.DriverManager

/** Creates realistic, slightly messy source data: CSV, JSON, text, a database table, and a large Parquet dataset. */
object MakeSources {
  def write(path: String, lines: Seq[String]): Unit = {
    Files.createDirectories(Paths.get(path).getParent); Files.write(Paths.get(path), lines.mkString("\n").concat("\n").getBytes("UTF-8"))
  }
  def main(args: Array[String]): Unit = {
    // 1. Orders: three daily CSV files, with a few problems hidden inside
    for (day <- 1 to 3) {
      val rows = (1 to 1000).map { i =>
        val id = f"O$day%d$i%04d"; val cust = f"C${(i * 7) % 300 + 1}%03d"; val prod = f"P${(i * 13) % 250 + 1}%03d"
        val qty = (i % 5) + 1; val price = f"${(i * 37 % 9000) / 100.0 + 1}%.2f"
        s"$id,2026-11-0$day,$cust,$prod,$qty,$price,\"${if (i % 3 == 0) "Gift, wrapped" else "Standard"}\""
      }
      val broken = day match {
        case 1 => Seq(s"O1BAD1,2026-11-01,C001,P001,abc,9.99,\"Standard\"",       // quantity is not a number
                      s"O1BAD2,2026-11-01,C002,P002,1",                              // too few fields
                      s"O1NULL,2026-11-01,C003,P003,NA,4.50,\"Standard\"")           // NA means "missing"
        case 2 => Seq(s"O2BAD1,2026-11-32,C004,P004,2,3.00,\"Standard\"")             // a date that doesn't exist
        case _ => Seq.empty
      }
      write(s"sources/orders/orders-2026-11-0$day.csv", Seq("order_id,order_date,customer_id,product_id,quantity,unit_price,packing") ++ rows ++ broken)
    }
    // 2. Customers: JSON Lines with nested objects and arrays, and one broken line
    val cities = Seq("Leeds", "Bristol", "Glasgow", "Cardiff", "Belfast")
    val customers = (1 to 300).map { i =>
      val tags = if (i % 4 == 0) """["vip","newsletter"]""" else if (i % 2 == 0) """["newsletter"]""" else "[]"
      val email = if (i % 25 == 0) "null" else s""""customer$i@example.com""""
      f"""{"customer_id":"C$i%03d","name":"Customer $i","email":$email,"address":{"city":"${cities(i % 5)}","postcode":"AB${i % 90 + 10} ${i % 9}XY"},"tags":$tags,"since":"20${10 + i % 16}-0${i % 9 + 1}-15"}"""
    } :+ """{"customer_id":"C999","name":"Broken record","address":{"city":"Leeds"""
    write("sources/customers/customers.json", customers)
    // 3. Application log lines: plain text
    val levels = Seq("INFO", "INFO", "INFO", "WARN", "ERROR")
    write("sources/events/app.log", (1 to 2000).map(i => f"2026-11-0${i % 3 + 1} ${i % 24}%02d:${i % 60}%02d:00 ${levels(i % 5)}%-5s checkout user=C${i % 300 + 1}%03d ms=${i * 17 % 900 + 20}"))
    // 4. Products: a table in a relational database (H2), created with plain JDBC
    Files.createDirectories(Paths.get("sources"))
    val conn = DriverManager.getConnection(Common.H2, "sa", "")
    val st = conn.createStatement()
    st.execute("DROP TABLE IF EXISTS products")
    st.execute("CREATE TABLE products (product_id VARCHAR(4) PRIMARY KEY, id INT, name VARCHAR(40), category VARCHAR(20), list_price DECIMAL(8,2))")
    val ins = conn.prepareStatement("INSERT INTO products VALUES (?, ?, ?, ?, ?)")
    val cats = Seq("Food", "Garden", "Kitchen", "Toys", "Books")
    for (i <- 1 to 250) { ins.setString(1, f"P$i%03d"); ins.setInt(2, i); ins.setString(3, s"Product $i"); ins.setString(4, cats(i % 5)); ins.setBigDecimal(5, new java.math.BigDecimal(f"${i % 90 + 0.99}%.2f")); ins.executeUpdate() }
    conn.close()
    // 5. A large dataset for the format, compression and partitioning experiments (Spark writes it)
    val spark = Common.session("make-sources")
    spark.range(0, 3000000, 1, 6).select(
        format_string("S%08d", col("id")).as("id"),
        date_add(lit("2025-01-01"), (col("id") * 13 % 700).cast("int")).as("date"),
        format_string("ST%02d", col("id") * 7 % 40 + 1).as("store"),
        format_string("P%03d", col("id") * 31 % 250 + 1).as("product"),
        (col("id") % 5 + 1).cast("int").as("quantity"),
        round((col("id") * 7907 % 9000) / 100.0 + 1, 2).as("price"))
      .write.mode("overwrite").parquet("data/sales")
    println("sources: 3 order CSV files, customers.json, app.log, H2 table products (250 rows); data/sales: 3,000,000 rows (Parquet)")
    spark.stop()
  }
}
