package lake

import org.apache.spark.sql.functions._
import org.apache.spark.sql.SaveMode

/** Synthetic data for an online shop: no real people or companies.
  *  data/history/  customers (20,000), products (300), orders (1,000,000, Jan 2025 - Oct 2026), order_lines (~2.5 M), as Parquet
  *  data/changes/2026-11-0N/  three days of order changes as JSON: new orders and status updates, with planted problems. */
object MakeShop {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("make-shop")
    val H = "data/history"
    // deterministic "random" numbers: the same every run, but without visible patterns
    def r(seed: Int, n: Int) = pmod(hash(col("id"), lit(seed)), lit(n))
    val countries = array(Seq(("UK", 30), ("Germany", 20), ("France", 15), ("Spain", 10), ("Italy", 10), ("Netherlands", 7), ("Ireland", 5), ("Poland", 3))
      .flatMap { case (c, w) => Seq.fill(w)(c) }.map(lit): _*)                          // 100 slots, weighted by country
    val customers = spark.range(1, 20001).select(
      format_string("C%05d", col("id")).as("customer_id"),
      concat(lit("Customer "), col("id")).as("name"),
      element_at(countries, (r(1, 100) + 1).cast("int")).as("country"),
      when(r(2, 5) === 0, "BUSINESS").otherwise("CONSUMER").as("segment"),
      date_add(lit("2023-01-01").cast("date"), r(3, 1000).cast("int")).as("signup_date"))
    val categories = array(Seq("Books", "Electronics", "Garden", "Kitchen", "Sports", "Toys").map(lit): _*)
    val products = spark.range(1, 301).select(
      format_string("P%03d", col("id")).as("product_id"),
      concat(lit("Product "), col("id")).as("name"),
      element_at(categories, (col("id") % 6 + 1).cast("int")).as("category"),
      round(lit(4.99) + r(4, 20000) / 100.0, 2).cast("decimal(10,2)").as("price"))
    // 1,000,000 orders spread evenly over 669 days; customers 18,001-20,000 never order
    val statuses = array(Seq.fill(14)("DELIVERED") ++ Seq("SHIPPED", "SHIPPED", "CANCELLED", "RETURNED", "PLACED", "PLACED") map lit: _*)
    val ordersBase = spark.range(1, 1000001).select(
      col("id"),
      format_string("O%07d", col("id")).as("order_id"),
      format_string("C%05d", r(5, 18000) + 1).as("customer_id"),
      (lit("2025-01-01 00:00:00").cast("timestamp") + make_dt_interval(lit(0), lit(0), lit(0), floor((col("id") - 1) * 57.8).cast("decimal(18,6)"))).as("order_ts"),
      element_at(statuses, (r(6, 20) + 1).cast("int")).as("status"),
      element_at(array(lit("WEB"), lit("WEB"), lit("APP"), lit("APP"), lit("STORE")), (r(7, 5) + 1).cast("int")).as("channel"))
    val lines = ordersBase.select(col("id"), col("order_id"), explode(sequence(lit(1), (r(8, 4) + 1).cast("int"))).as("line_no"))
      .withColumn("product_id", format_string("P%03d", pmod(hash(col("id"), col("line_no")), lit(300)) + 1))
      .withColumn("qty", (pmod(hash(col("line_no"), col("id")), lit(3)) + 1).cast("int"))
      .join(products.select("product_id", "price"), "product_id")
      .select(col("order_id"), col("line_no"), col("product_id"), col("qty"), col("price").as("unit_price"))
    customers.write.mode(SaveMode.Overwrite).parquet(s"$H/customers")
    products.write.mode(SaveMode.Overwrite).parquet(s"$H/products")
    lines.repartition(4).write.mode(SaveMode.Overwrite).parquet(s"$H/order_lines")
    val amounts = spark.read.parquet(s"$H/order_lines").groupBy("order_id").agg(sum(col("qty") * col("unit_price")).cast("decimal(12,2)").as("amount"))
    ordersBase.drop("id").join(amounts, "order_id")
      .withColumn("updated_at", least(col("order_ts") + expr("INTERVAL 3 DAYS") * (col("status") =!= "PLACED").cast("int"),
        lit("2026-10-31 23:59:59").cast("timestamp")))                                                  // last change, before November
      .repartition(4).write.mode(SaveMode.Overwrite).parquet(s"$H/orders")

    // ---- three days of changes, as a source system would send them (JSON lines) ----
    def day(d: Int) = lit(s"2026-11-0$d 06:00:00").cast("timestamp")
    def newOrders(d: Int) = spark.range(1000001 + (d - 1) * 20000, 1000001 + d * 20000).select(
      format_string("O%07d", col("id")).as("order_id"), format_string("C%05d", r(5, 18000) + 1).as("customer_id"),
      lit("PLACED").as("status"), round(lit(20) + r(9, 30000) / 100.0, 2).cast("decimal(12,2)").as("amount"),
      element_at(array(lit("WEB"), lit("WEB"), lit("APP"), lit("APP"), lit("STORE")), (r(7, 5) + 1).cast("int")).as("channel"),
      (day(d) + make_dt_interval(lit(0), lit(0), lit(0), (col("id") % 50000).cast("decimal(18,6)"))).as("changed_at"))
    def updates(from: Long, to: Long, step: Int, status: String, d: Int, offsetH: Int = 0) =
      spark.range(from, to, step).select(format_string("O%07d", col("id")).as("order_id"), lit(null).cast("string").as("customer_id"),
        lit(status).as("status"), lit(null).cast("decimal(12,2)").as("amount"), lit(null).cast("string").as("channel"),
        (day(d) + make_dt_interval(lit(0), lit(offsetH), lit(0), (col("id") % 3600).cast("decimal(18,6)"))).as("changed_at"))
    val d1 = newOrders(1).unionByName(updates(970001, 1000001, 2, "SHIPPED", 1, 2))                       // 20,000 new + 15,000 shipped
    val d2u = updates(1000001, 1020001, 1, "SHIPPED", 2, 2)
    val d2 = newOrders(2).unionByName(d2u).unionByName(d2u.limit(500))                                      // + 500 rows sent twice
    val d3 = newOrders(3).withColumn("coupon_code", when(col("order_id").substr(-1, 1) === "7", lit("WELCOME10")))  // a NEW column
      .unionByName(updates(1020001, 1040001, 1, "SHIPPED", 3, 2), allowMissingColumns = true)
      .unionByName(updates(1000001, 1020001, 1, "DELIVERED", 3, 3), allowMissingColumns = true)
      .unionByName(updates(970001, 970401, 2, "PLACED", 1, -1), allowMissingColumns = true)               // 200 LATE events, older than day 1's update
    Seq(1 -> d1, 2 -> d2, 3 -> d3).foreach { case (d, df) => df.coalesce(1).write.mode(SaveMode.Overwrite).json(s"data/changes/2026-11-0$d") }
    import spark.implicits._
    Seq("C00042", "C01234", "C17777").toDF("customer_id").coalesce(1).write.mode(SaveMode.Overwrite).option("header", "true").csv("data/changes/2026-11-03-erasure")

    println("history: " + Seq("customers", "products", "orders", "order_lines").map(t => f"$t ${spark.read.parquet(s"$H/$t").count()}%,d").mkString(", "))
    println("changes: " + (1 to 3).map(d => f"2026-11-0$d ${spark.read.json(s"data/changes/2026-11-0$d").count()}%,d rows").mkString(", ") + "; erasure requests: 3")
    spark.stop()
  }
}
