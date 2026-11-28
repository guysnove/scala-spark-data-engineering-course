package apis

/** Closures: what your functions take with them to the executors. And the two kinds of shared variables. */
object SharedVariables {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("shared-variables"); val sc = spark.sparkContext
    val lines = sc.textFile("data/sales").filter(!_.startsWith("id")).map(_.split(","))

    // WRONG: each task gets its own COPY of `returns`; the driver's variable never changes
    var returns = 0
    lines.foreach(a => if (a(4).toInt < 0) returns += 1)
    println(s"var counted in foreach:  returns = $returns")

    // RIGHT: an accumulator: tasks add to it, the driver reads the total
    val acc = sc.longAccumulator("returns")
    lines.foreach(a => if (a(4).toInt < 0) acc.add(1))
    println(s"longAccumulator:         returns = ${acc.value}")

    // A broadcast variable: one read-only copy per executor, instead of one per task
    val regionOf = Map("ST01" -> "South", "ST02" -> "East", "ST03" -> "West", "ST04" -> "North")
    val bc = sc.broadcast(regionOf)
    val firstFour = lines.filter(a => bc.value.contains(a(2))).map(a => bc.value(a(2))).countByValue()
    println(s"broadcast lookup:        ${firstFour.toSeq.sorted.mkString(", ")}")

    // Functions must be serialisable: this class isn't, so using its method inside map fails
    class Pricing { val vat = 1.2; def gross(p: Double) = p * vat }
    val pricing = new Pricing
    try lines.map(a => pricing.gross(a(5).toDouble)).take(1)
    catch { case e: org.apache.spark.SparkException => println(s"SparkException: ${e.getMessage.take(60)} (cause: ${e.getCause.getClass.getSimpleName})") }
    val vat = pricing.vat                                                // copy the value you need into a local val
    println(f"with a local val:        first gross price ${lines.map(a => a(5).toDouble * vat).first()}%.2f")
    spark.stop()
  }
}
