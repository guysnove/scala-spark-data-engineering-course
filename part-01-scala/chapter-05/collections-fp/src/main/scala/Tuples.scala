// Tuples: a few values of different types, grouped without defining a class.
object Tuples {
  def minMax(xs: List[BigDecimal]): (BigDecimal, BigDecimal) = (xs.min, xs.max)   // return two values

  def main(args: Array[String]): Unit = {
    val tx = ("2026-11-03", "NW-1001", BigDecimal("300.00"))
    println(s"tx = $tx; date ${tx._1}; amount ${tx._3}")
    val (date, account, amount) = tx                                         // destructure
    println(s"$account on $date: £$amount")
    val (lo, hi) = minMax(List(BigDecimal("72.40"), BigDecimal("1240.00"), BigDecimal("49.99")))
    println(s"smallest £$lo, largest £$hi")
    val pair = "NW-1001" -> "Amara"                                          // -> makes a 2-tuple
    println(s"pair = $pair; swapped ${pair.swap}")
    val names = List("Amara", "Ben", "Chloe"); val balances = List(-135, -75, 2800)
    println(s"zip: ${names.zip(balances)}")
  }
}
