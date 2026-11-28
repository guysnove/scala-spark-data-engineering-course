// fold and reduce: combine all elements into one result.
object FoldReduce {
  def main(args: Array[String]): Unit = {
    val amounts = List(BigDecimal("1850.00"), BigDecimal("-300.00"), BigDecimal("-1240.00"), BigDecimal("-72.40"))

    val total = amounts.foldLeft(BigDecimal(0))((acc, a) => acc + a)    // start, then combine step by step
    println(s"foldLeft total: $total")
    val closing = amounts.foldLeft(BigDecimal("250.00"))(_ + _)
    println(s"opening 250.00 -> closing $closing")
    val largest = amounts.reduce((a, b) => if (a > b) a else b)        // no start value: uses the first element
    println(s"reduce max: $largest")
    println(s"running balances (scanLeft): ${amounts.scanLeft(BigDecimal("250.00"))(_ + _)}")
    val described = amounts.foldLeft("")((text, a) => if (text.isEmpty) a.toString else s"$text | $a")
    println(s"fold into text: $described")
    println(s"built-ins: sum ${amounts.sum}, max ${amounts.max}, min ${amounts.min}, count<0 ${amounts.count(_ < 0)}")

    val none = List[BigDecimal]()
    println(s"foldLeft on empty: ${none.foldLeft(BigDecimal(0))(_ + _)}")
    try println(none.reduce(_ + _)) catch { case e: UnsupportedOperationException => println(s"reduce on empty: ${e.getMessage}") }
    println(s"reduceOption on empty: ${none.reduceOption(_ + _)}")
  }
}
