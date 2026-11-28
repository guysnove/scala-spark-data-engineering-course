// Independent A: money with a currency. Adding different currencies by accident is impossible: plus returns an Option.
sealed trait Currency { def symbol: String }
case object GBP extends Currency { val symbol = "£" }
case object EUR extends Currency { val symbol = "€" }

class Amount private (val pence: Long, val currency: Currency) {
  def plus(other: Amount): Option[Amount] =
    if (other.currency == currency) Some(new Amount(pence + other.pence, currency)) else None
  def +!(other: Amount): Amount = {                       // the strict version: fail loudly with a clear message
    require(other.currency == currency, s"cannot add ${other.currency} to $currency")
    new Amount(pence + other.pence, currency)
  }
  override def toString = f"${currency.symbol}${pence / 100}.${pence % 100}%02d"
}

object Amount {
  def apply(units: Int, cents: Int, currency: Currency): Amount = new Amount(units * 100L + cents, currency)
}

object CurrencyMoney {
  def main(args: Array[String]): Unit = {
    val a = Amount(10, 50, GBP); val b = Amount(2, 25, GBP); val e = Amount(5, 0, EUR)
    println(s"$a plus $b = ${a.plus(b)}")
    println(s"$a plus $e = ${a.plus(e)}")
    try println(a +! e) catch { case ex: IllegalArgumentException => println(s"Refused: ${ex.getMessage}") }
  }
}
