package etl

import org.apache.spark.sql.functions._
import org.apache.spark.sql.{Column, DataFrame, SaveMode}

/** Synthetic raw data for a pharmacy chain (no real people, products or prices). What the source systems deliver:
  *   data/landing/reference/stores.json, products.csv      reference data
  *   data/landing/dispensing/dispensing_2026-11-0N.csv     one file per day, source column names and formats
  * Planted on purpose: exact re-sent rows, VOID transactions, 150 late rows for 3 Nov inside the 6 Nov file,
  * and a price error for P007 in the 4 Nov file, corrected in data/redelivery/ (the producer re-delivers the day). */
object MakeRaw {
  def r(seed: Int, n: Int): Column = pmod(hash(col("id"), lit(seed)), lit(n))
  val categories = Seq("Analgesic", "Antibiotic", "Cardiovascular", "Respiratory", "Vitamin", "Dermatology")

  /** Write a DataFrame as exactly one file with the given name (Spark writes a folder of part files). */
  def writeOne(df: DataFrame, format: String, path: String): Unit = {
    val tmp = path + ".tmp"
    df.coalesce(1).write.mode(SaveMode.Overwrite).option("header", "true").format(format).save(tmp)
    val part = new java.io.File(tmp).listFiles().find(_.getName.startsWith("part-")).get
    val target = new java.io.File(path); target.getParentFile.mkdirs(); target.delete()
    java.nio.file.Files.move(part.toPath, target.toPath)
    new java.io.File(tmp).listFiles().foreach(_.delete()); new java.io.File(tmp).delete()
  }

  def main(args: Array[String]): Unit = {
    val spark = Common.session("make-raw", delta = false)
    val stores = spark.range(1, 21).select(format_string("S%02d", col("id")).as("store_id"), format_string("Pharmacy %02d", col("id")).as("name"),
      element_at(array(Seq("North", "South", "East", "West").map(lit): _*), (r(1, 4) + 1).cast("int")).as("region"),
      date_add(lit("2015-01-01").cast("date"), r(2, 3000).cast("int")).cast("string").as("opened"))
    writeOne(stores, "json", "data/landing/reference/stores.json")
    val products = spark.range(1, 81).select(format_string("P%03d", col("id")).as("product_id"), format_string("Product %03d", col("id")).as("name"),
      element_at(array(categories.map(lit): _*), (r(3, 6) + 1).cast("int")).as("category"), round(lit(2.5) + r(4, 4000) / 100.0, 2).as("list_price"))
    writeOne(products, "csv", "data/landing/reference/products.csv")
    val price = products.select(col("product_id"), col("list_price"))

    def day(d: Int, n: Int, eventDay: Int, idBase: Long, priceBug: Boolean): DataFrame = {
      val base = spark.range(idBase, idBase + n).select(col("id"),
        format_string("T%07d", col("id")).as("TXN_ID"),
        format_string(" s%02d ", r(10 + d, 20) + 1).as("STORE"),                               // the source sends lower case (the CSV writer drops the spaces)
        format_string("P%03d", r(20 + d, 80) + 1).as("ITEM"),
        (r(30 + d, 3) + 1).as("QTY"),
        format_string("%02d/11/2026 %02d:%02d", lit(eventDay), (r(40 + d, 12) + 8).cast("int"), r(50 + d, 60).cast("int")).as("DISPENSED"),
        element_at(array(lit("N"), lit("N"), lit("I"), lit("C")), (r(60 + d, 4) + 1).cast("int")).as("PAYER"),
        when(r(70 + d, 100) < 3, lit("VOID")).otherwise(lit("ok")).as("STATUS"))
      base.join(price, base("ITEM") === price("product_id"))
        .withColumn("PRICE", format_string("%.2f", when(lit(priceBug) && col("ITEM") === "P007", col("list_price") * 10).otherwise(col("list_price"))))
        .select("id", "TXN_ID", "STORE", "ITEM", "QTY", "PRICE", "DISPENSED", "PAYER", "STATUS")
    }
    def resend(df: DataFrame) = df.unionByName(df.filter(pmod(hash(col("id"), lit(9)), lit(200)) === 0))   // 0.5% sent twice
    for (d <- 1 to 7) {
      var df = resend(day(d, 6000 + 150 * (d % 3), d, d * 100000L, priceBug = d == 4))
      if (d == 6) df = df.unionByName(day(6, 150, 3, 690000L, priceBug = false))             // late: dispensed on 3 Nov, delivered on 6 Nov
      writeOne(df.drop("id").orderBy("TXN_ID"), "csv", f"data/landing/dispensing/dispensing_2026-11-$d%02d.csv")
      if (d == 4) writeOne(resend(day(4, 6000 + 150 * (4 % 3), 4, 400000L, priceBug = false)).drop("id").orderBy("TXN_ID"), "csv", "data/redelivery/dispensing_2026-11-04.csv")
    }
    for (f <- new java.io.File("data/landing/dispensing").listFiles().sortBy(_.getName))
      println(f"${f.getName}%-28s ${scala.io.Source.fromFile(f).getLines().size - 1}%,6d rows")
    println("reference: 20 stores, 80 products; redelivery: dispensing_2026-11-04.csv (P007 price corrected)")
    spark.stop()
  }
}
