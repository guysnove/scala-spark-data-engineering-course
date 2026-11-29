package io

import org.apache.spark.sql.functions._

/** CSV: schema inference vs an explicit schema, null markers, and the three ways to handle malformed records. */
object ReadCsv {
  val Schema = "order_id STRING, order_date DATE, customer_id STRING, product_id STRING, quantity INT, unit_price DECIMAL(8,2), packing STRING"
  def main(args: Array[String]): Unit = {
    val spark = Common.session("read-csv")
    val base = spark.read.option("header", "true")

    val inferred = base.option("inferSchema", "true").csv("sources/orders")
    println(s"inferred: ${inferred.schema.fields.map(f => s"${f.name}:${f.dataType.simpleString}").mkString(", ")}")

    val typed = base.schema(Schema).option("nullValue", "NA").csv("sources/orders")      // "NA" in the file means null
    println(s"explicit: ${typed.schema.fields.map(f => s"${f.name}:${f.dataType.simpleString}").mkString(", ")}")
    typed.filter(col("order_id").isin("O10003", "O1NULL", "O1BAD1", "O1BAD2", "O2BAD1")).show(truncate = false)

    // PERMISSIVE (the default): keep every line; bad values become null; keep the raw line in a corrupt-record column
    val permissive = base.schema(Schema + ", _corrupt_record STRING").option("nullValue", "NA")
      .option("mode", "PERMISSIVE").option("columnNameOfCorruptRecord", "_corrupt_record").csv("sources/orders").cache()
    println(s"PERMISSIVE:    ${permissive.count()} rows, of which corrupt: ${permissive.filter(col("_corrupt_record").isNotNull).count()}")
    permissive.filter(col("_corrupt_record").isNotNull).select("order_id", "quantity", "order_date", "_corrupt_record").show(truncate = false)

    val dropped = base.schema(Schema).option("nullValue", "NA").option("mode", "DROPMALFORMED").csv("sources/orders")
    println(s"DROPMALFORMED: count() = ${dropped.count()}  (count() needs no columns, so Spark doesn't even parse them!)")
    println(s"DROPMALFORMED: after cache(), count() = ${dropped.cache().count()}  (now every column is parsed, and bad lines dropped)")

    try base.schema(Schema).option("nullValue", "NA").option("mode", "FAILFAST").csv("sources/orders").collect()
    catch { case e: Exception =>
      val causes = Iterator.iterate[Throwable](e)(_.getCause).takeWhile(_ != null).toList
      println(s"FAILFAST:      the job failed. Root cause: ${causes.last.getClass.getSimpleName}: ${causes.last.getMessage}")
      println(s"               ${causes.map(_.getMessage).find(_.contains("MALFORMED")).getOrElse("").split("\n").head.take(110)}")
    }
    spark.stop()
  }
}
