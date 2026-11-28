package apis

/** Nulls meet Scala types: a nullable column needs an Option field. */
case class Line(store: String, quantity: Int)
case class SafeLine(store: String, quantity: Option[Int])

object NullsInDatasets {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("nulls-in-datasets")
    import spark.implicits._
    val df = Seq(("ST01", Some(3)), ("ST02", None)).toDF("store", "quantity")   // the second quantity is null
    df.printSchema()

    try println(df.as[Line].collect().mkString(", "))
    catch { case e: Exception => println(s"as[Line] failed: ${e.getClass.getSimpleName}: ${e.getMessage.split("\n").take(2).mkString(" ").take(150)}") }

    val safe = df.as[SafeLine]
    println(s"as[SafeLine]: ${safe.collect().mkString(", ")}")
    println(s"total quantity: ${safe.map(_.quantity.getOrElse(0)).reduce(_ + _)}")
    spark.stop()
  }
}
