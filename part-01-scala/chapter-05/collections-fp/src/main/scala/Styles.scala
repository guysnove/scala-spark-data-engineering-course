// The same report, imperative and functional.
object Styles {
  val amounts = List(BigDecimal("72.40"), BigDecimal("1240.00"), BigDecimal("49.99"), BigDecimal("610.00"), BigDecimal("180.00"))

  def imperative(): (BigDecimal, Int) = {
    var total = BigDecimal(0); var count = 0
    for (a <- amounts) {
      if (a >= 100) { total += a * BigDecimal("0.01"); count += 1 }
    }
    (total, count)
  }

  def functional(): (BigDecimal, Int) = {
    val large = amounts.filter(_ >= 100)
    (large.map(_ * BigDecimal("0.01")).sum, large.size)
  }

  def main(args: Array[String]): Unit = {
    println(s"imperative: ${imperative()}")
    println(s"functional: ${functional()}")
  }
}
