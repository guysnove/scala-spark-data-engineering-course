// Functions are values: store them, pass them in, return them.
object HigherOrder {
  val addVat: BigDecimal => BigDecimal = amount => amount * BigDecimal("1.20")    // a function value (a lambda)
  val double = (x: Int) => x * 2                                                  // type written on the parameter

  def applyTwice(f: Int => Int, x: Int): Int = f(f(x))                            // takes a function

  def feeAt(rate: BigDecimal): BigDecimal => BigDecimal =                          // returns a function
    amount => (amount * rate).setScale(2, BigDecimal.RoundingMode.HALF_UP)

  def main(args: Array[String]): Unit = {
    println(s"addVat(100) = ${addVat(BigDecimal(100))}")
    println(s"applyTwice(double, 5) = ${applyTwice(double, 5)}")
    println(s"applyTwice(x => x + 10, 5) = ${applyTwice(x => x + 10, 5)}")
    println(s"applyTwice(_ * 3, 5) = ${applyTwice(_ * 3, 5)}")                   // placeholder syntax
    val studentFee = feeAt(BigDecimal("0.005")); val standardFee = feeAt(BigDecimal("0.01"))
    println(s"fee on £420: student ${studentFee(BigDecimal(420))}, standard ${standardFee(BigDecimal(420))}")
    val ops: Map[String, (Int, Int) => Int] = Map("add" -> (_ + _), "max" -> ((a, b) => if (a > b) a else b))
    for ((name, f) <- ops) println(s"$name(7, 3) = ${f(7, 3)}")
  }
}
