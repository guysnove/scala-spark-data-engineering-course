package retail

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._
import io.delta.tables.DeltaTable

// Chapter 1: look inside the tables the pipeline wrote.   runMain retail.Peek data
object Peek {
  def main(args: Array[String]): Unit = {
    val data = args.headOption.getOrElse("data")
    val spark = SparkSession.builder().appName("Peek").master("local[*]")
      .config("spark.sql.extensions", "io.delta.sql.DeltaSparkSessionExtension")
      .config("spark.sql.catalog.spark_catalog", "org.apache.spark.sql.delta.catalog.DeltaCatalog")
      .getOrCreate()
    val bronze = spark.read.format("delta").load(s"$data/lake/bronze/sales")
    val silver = spark.read.format("delta").load(s"$data/lake/silver/sales")
    val quarantine = spark.read.format("delta").load(s"$data/lake/quarantine/sales")

    println("== Bronze: every column is text, plus where and when it came from")
    bronze.printSchema()
    println("== Silver: real types")
    silver.printSchema()
    println("== Quarantine: one example of each problem")
    val firstOfEach = quarantine.groupBy("problem").agg(min("transaction_id").as("transaction_id"))
    quarantine.join(firstOfEach, Seq("problem", "transaction_id")).dropDuplicates("transaction_id")
      .select("problem", "sold_at", "sold_at_raw", "quantity", "quantity_raw", "source_file")
      .orderBy("problem").show(truncate = false)
    println("== Duplicates in bronze: transaction ids that arrived more than once")
    bronze.groupBy("transaction_id").count().filter(col("count") > 1)
      .agg(count("*").as("ids_sent_twice"), sum(col("count") - 1).as("extra_rows")).show()
    println("== The silver table's history (its _delta_log)")
    DeltaTable.forPath(spark, s"$data/lake/silver/sales").history()
      .select("version", "operation", "operationMetrics.numOutputRows").show(truncate = false)
    spark.stop()
  }
}
