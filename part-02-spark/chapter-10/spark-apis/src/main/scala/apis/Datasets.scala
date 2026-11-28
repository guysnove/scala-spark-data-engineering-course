package apis

import org.apache.spark.sql.{Dataset, Encoders}
import org.apache.spark.sql.functions._

/** Datasets: distributed collections of Scala objects, with an Encoder that converts them to Spark's binary format. */
object Datasets {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("datasets")
    import spark.implicits._                                             // encoders for case classes and basic types

    val sales: Dataset[Sale]   = spark.read.option("header", "true").schema(Common.SalesSchema).csv("data/sales").as[Sale]
    val stores: Dataset[Store] = spark.read.option("header", "true").schema(Common.StoresSchema).csv("data/stores").as[Store]

    val first: Sale = sales.head()                                      // a real Scala object: fields checked by the compiler
    println(s"first: $first; first.quantity * first.price = ${first.quantity * first.price}")

    // Typed transformations: plain Scala functions on Sale objects
    val sold    = sales.filter(s => s.quantity > 0)
    val revenue = sold.map(s => (s.store, s.quantity * s.price))         // Dataset[(String, Double)]
    val byStore = revenue.groupByKey(_._1).mapValues(_._2).reduceGroups(_ + _)
    println(s"typed groupByKey/reduceGroups: ${byStore.count()} stores, e.g. ${byStore.orderBy($"key").first()}")

    // A typed join keeps both objects
    val pairs: Dataset[(Sale, Store)] = sold.joinWith(stores, sold("store") === stores("store"))
    println(s"joinWith: ${pairs.head()}")

    // Datasets also accept column expressions (untyped), and DataFrame = Dataset[Row]
    sold.groupBy($"store").agg(round(sum($"quantity" * $"price"), 2).as("revenue")).orderBy($"store").show(3)

    // Encoders: how objects become Spark's internal rows
    println(s"Encoder[Sale] schema: ${Encoders.product[Sale].schema.simpleString}")
    println(s"Kryo encoder schema:  ${Encoders.kryo[Sale].schema.simpleString}   (one opaque binary column)")
    spark.stop()
  }
}
