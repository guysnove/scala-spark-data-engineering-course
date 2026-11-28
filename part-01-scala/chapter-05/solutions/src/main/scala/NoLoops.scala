// Guided 2: LoopVersion's four results, without var.
object NoLoops {
  import LoopVersion.{Entry, entries}
  def main(args: Array[String]): Unit = {
    val deposits = entries.filter(_.kind == "DEPOSIT").map(_.amount).sum
    val payments = entries.count(_.kind == "PAYMENT")
    val largestWithdrawal = entries.filter(_.kind == "WITHDRAWAL").map(_.amount).maxOption.getOrElse(BigDecimal(0))
    val balances = entries.scanLeft(BigDecimal("250.00"))((bal, e) => if (e.kind == "DEPOSIT") bal + e.amount else bal - e.amount)
    println(s"deposits $deposits, payments $payments, largest withdrawal $largestWithdrawal")
    println(s"balances $balances")
  }
}
