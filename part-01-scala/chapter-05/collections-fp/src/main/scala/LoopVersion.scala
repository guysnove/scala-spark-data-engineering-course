// Guided exercise 2 starts here: four results computed with vars and loops. Rewrite them without var.
object LoopVersion {
  case class Entry(kind: String, amount: BigDecimal)
  val entries = List(Entry("DEPOSIT", BigDecimal("1850.00")), Entry("WITHDRAWAL", BigDecimal("300.00")), Entry("PAYMENT", BigDecimal("1240.00")),
                     Entry("WITHDRAWAL", BigDecimal("50.00")), Entry("DEPOSIT", BigDecimal("75.00")), Entry("PAYMENT", BigDecimal("72.40")))

  def main(args: Array[String]): Unit = {
    var deposits = BigDecimal(0); var payments = 0; var largestWithdrawal = BigDecimal(0)
    var balance = BigDecimal("250.00"); var balances = List(balance)
    for (e <- entries) {
      if (e.kind == "DEPOSIT") deposits += e.amount
      if (e.kind == "PAYMENT") payments += 1
      if (e.kind == "WITHDRAWAL" && e.amount > largestWithdrawal) largestWithdrawal = e.amount
      balance = if (e.kind == "DEPOSIT") balance + e.amount else balance - e.amount
      balances = balances :+ balance
    }
    println(s"deposits $deposits, payments $payments, largest withdrawal $largestWithdrawal")
    println(s"balances $balances")
  }
}
