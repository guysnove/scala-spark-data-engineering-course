package solutions

import org.apache.spark.sql.functions._

/** Guided 1-3: the top 3 products by quantity sold, with an RDD, a DataFrame and a Dataset. */
case class ProductTotal(product: String, quantity: Long)

object TopProducts {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("top-products"); val sc = spark.sparkContext
    import spark.implicits._

    // Guided 1: pair RDD
    val rddTop = sc.textFile(s"${Common.Data}/sales").filter(!_.startsWith("id")).map(_.split(","))
      .map(a => (a(3), a(4).toLong)).filter(_._2 > 0)
      .reduceByKey(_ + _)
      .takeOrdered(3)(Ordering.by { case (p, q) => (-q, p) })
    println(s"RDD:       ${rddTop.mkString(", ")}")

    // Guided 2: DataFrame
    val sales = spark.read.option("header", "true").schema(Common.SalesSchema).csv(s"${Common.Data}/sales")
    val dfTop = sales.filter(col("quantity") > 0).groupBy("product").agg(sum("quantity").as("quantity"))
      .orderBy(desc("quantity"), col("product")).limit(3)
    println(s"DataFrame: ${dfTop.collect().map(r => (r.getString(0), r.getLong(1))).mkString(", ")}")
    dfTop.explain()

    // Guided 3: Dataset
    val dsTop = sales.as[Sale].filter(_.quantity > 0)
      .groupByKey(_.product).mapGroups((p, it) => ProductTotal(p, it.map(_.quantity.toLong).sum))
      .orderBy($"quantity".desc, $"product").limit(3)
    println(s"Dataset:   ${dsTop.collect().mkString(", ")}")
    spark.stop()
  }
}
