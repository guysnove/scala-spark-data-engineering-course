// Sealed traits and algebraic data types: a closed set of cases the compiler knows completely.
sealed trait Transaction { def amount: BigDecimal }
case class Deposit(amount: BigDecimal, source: String) extends Transaction
case class Withdrawal(amount: BigDecimal, atm: String) extends Transaction
case class Transfer(amount: BigDecimal, toAccount: String) extends Transaction
case class Fee(amount: BigDecimal, reason: String) extends Transaction

object Sealed {
  def effect(t: Transaction): BigDecimal = t match {         // the compiler checks that every case is handled
    case Deposit(a, _)    => a
    case Withdrawal(a, _) => -a
    case Transfer(a, _)   => -a
    case Fee(a, _)        => -a
  }

  def describe(t: Transaction): String = t match {
    case Deposit(a, src)               => s"deposit of £$a from $src"
    case Withdrawal(a, atm) if a > 300 => s"LARGE cash withdrawal of £$a at $atm"
    case Withdrawal(a, atm)            => s"cash withdrawal of £$a at $atm"
    case Transfer(a, to)               => s"transfer of £$a to $to"
    case Fee(a, why)                   => s"fee of £$a ($why)"
  }

  def main(args: Array[String]): Unit = {
    val month = List(Deposit(BigDecimal("1850.00"), "salary"), Withdrawal(BigDecimal("400.00"), "Cardiff Bay"),
                     Transfer(BigDecimal("500.00"), "NW-2002"), Fee(BigDecimal("15.00"), "overdraft"))
    var balance = BigDecimal("250.00")
    for (t <- month) { balance += effect(t); println(f"${describe(t)}%-48s balance £$balance%8s") }
  }
}
