// Currying and partial application: fix some arguments now, supply the rest later.
object Currying {
  def fee(rate: BigDecimal)(amount: BigDecimal): BigDecimal = (amount * rate).setScale(2, BigDecimal.RoundingMode.HALF_UP)  // two parameter lists

  def convert(rate: BigDecimal, fee: BigDecimal, amount: BigDecimal): BigDecimal = amount * rate - fee

  def main(args: Array[String]): Unit = {
    println(s"fee(0.01)(420) = ${fee(BigDecimal("0.01"))(420)}")
    val studentFee: BigDecimal => BigDecimal = fee(BigDecimal("0.005"))        // supply only the first list
    println(s"student fees: ${List(BigDecimal(420), BigDecimal(30)).map(studentFee)}")
    val toEuro = convert(BigDecimal("1.16"), BigDecimal("0.50"), _: BigDecimal)  // partial application with _
    println(s"£100 -> €${toEuro(100)}")
    val curried = (convert _).curried                                           // turn any function into a curried one
    println(s"curried: ${curried(BigDecimal("1.16"))(BigDecimal(0))(BigDecimal(10))}")
    println(s"foldLeft is curried too: ${List(1, 2, 3).foldLeft(0)(_ + _)}")
  }
}
