package solutions

import org.apache.spark.sql.SparkSession

case class Sale(id: String, date: java.sql.Date, store: String, product: String, quantity: Int, price: Double)

object Common {
  val Data = "../spark-apis/data"
  val SalesSchema = "id STRING, date DATE, store STRING, product STRING, quantity INT, price DOUBLE"
  def session(name: String): SparkSession = {
    val spark = SparkSession.builder().appName(name).master("local[2]").getOrCreate()
    spark.sparkContext.setLogLevel("WARN"); spark
  }
}
