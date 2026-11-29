package io

/** Schemas change over time. Parquet stores a schema per file; mergeSchema combines them. */
object SchemaEvolution {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("schema-evolution")
    import spark.implicits._
    // Version 1 of the orders feed: two columns
    Seq(("O1", 10), ("O2", 20)).toDF("order_id", "quantity").write.mode("overwrite").parquet("out/evolve/day=1")
    // Version 2 adds a column
    Seq(("O3", 30, "EUR")).toDF("order_id", "quantity", "currency").write.mode("overwrite").parquet("out/evolve/day=2")

    println("without mergeSchema (Spark takes the schema from one file):")
    spark.read.parquet("out/evolve").orderBy("order_id").show()
    println("with mergeSchema:")
    spark.read.option("mergeSchema", "true").parquet("out/evolve").orderBy("order_id").show()

    // An incompatible change: quantity becomes a string
    Seq(("O4", "forty")).toDF("order_id", "quantity").write.mode("overwrite").parquet("out/evolve/day=3")
    try spark.read.option("mergeSchema", "true").parquet("out/evolve").show()
    catch { case e: Exception => println(s"incompatible: ${e.getClass.getSimpleName}:\n  ${e.getMessage.split("\n").take(5).mkString("\n  ")}") }
    spark.stop()
  }
}
