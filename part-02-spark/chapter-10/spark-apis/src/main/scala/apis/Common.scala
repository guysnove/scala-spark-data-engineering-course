package apis

import org.apache.spark.sql.SparkSession

/** One sale line and one store: the same data as Chapter 9. */
case class Sale(id: String, date: java.sql.Date, store: String, product: String, quantity: Int, price: Double)
case class Store(store: String, region: String, city: String)

object Common {
  val SalesSchema  = "id STRING, date DATE, store STRING, product STRING, quantity INT, price DOUBLE"
  val StoresSchema = "store STRING, region STRING, city STRING"

  def session(name: String): SparkSession = {
    val spark = SparkSession.builder().appName(name).master("local[2]").getOrCreate()
    spark.sparkContext.setLogLevel("WARN")
    spark
  }
  def time[A](label: String)(body: => A): A = {
    val t0 = System.nanoTime(); val r = body
    println(f"$label%-40s ${(System.nanoTime() - t0) / 1e9}%6.2f s"); r
  }
}
