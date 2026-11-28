// Pure functions: same input -> same output, and nothing else happens.
object Purity {
  // pure: depends only on its parameters, changes nothing
  def interest(balance: BigDecimal, annualRate: BigDecimal): BigDecimal =
    (balance * annualRate / 12).setScale(2, BigDecimal.RoundingMode.HALF_UP)

  // impure: depends on (and changes) something outside itself
  var callCount = 0
  var rate = BigDecimal("0.04")
  def interestImpure(balance: BigDecimal): BigDecimal = {
    callCount += 1
    (balance * rate / 12).setScale(2, BigDecimal.RoundingMode.HALF_UP)
  }

  def main(args: Array[String]): Unit = {
    val a = interest(BigDecimal(1200), BigDecimal("0.04"))
    println(s"pure:   ${interest(BigDecimal(1200), BigDecimal("0.04"))} ${interest(BigDecimal(1200), BigDecimal("0.04"))}  (a = $a, a + a = ${a + a})")
    val b1 = interestImpure(BigDecimal(1200))
    rate = BigDecimal("0.05")                                  // something elsewhere changes
    val b2 = interestImpure(BigDecimal(1200))
    println(s"impure: $b1 then $b2 for the SAME call; callCount = $callCount")
    // referential transparency: a pure call can be replaced by its value
    val twice1 = interest(BigDecimal(1200), BigDecimal("0.04")) + interest(BigDecimal(1200), BigDecimal("0.04"))
    val x = interest(BigDecimal(1200), BigDecimal("0.04")); val twice2 = x + x
    println(s"replace call by value: $twice1 == $twice2 -> ${twice1 == twice2}")
    val i1 = interestImpure(BigDecimal(1200)) + interestImpure(BigDecimal(1200))
    val y = interestImpure(BigDecimal(1200)); val i2 = y + y
    println(s"impure version: equal results ${i1 == i2}, but callCount is now $callCount, not the same as before")
  }
}
