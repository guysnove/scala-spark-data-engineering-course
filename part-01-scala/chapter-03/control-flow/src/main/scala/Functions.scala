// Functions (methods): name a piece of work once, use it many times.
import scala.math.BigDecimal.RoundingMode

object Functions {
  // 1. parameters and a return type
  def interest(balance: BigDecimal, annualRate: BigDecimal): BigDecimal =
    (balance * annualRate / 12).setScale(2, RoundingMode.HALF_UP)

  // 2. a body with several lines: the LAST expression is the result
  def fee(amount: BigDecimal): BigDecimal = {
    val percent = amount * BigDecimal("0.015")
    val minimum = BigDecimal("0.50")
    percent.max(minimum).setScale(2, RoundingMode.HALF_UP)
  }

  // 3. default values for parameters
  def formatMoney(amount: BigDecimal, currency: String = "£"): String =
    s"$currency${amount.setScale(2, RoundingMode.HALF_UP)}"

  // 4. Unit: a function that does something instead of returning a value
  def printLine(label: String, amount: BigDecimal): Unit =
    println(f"$label%-22s ${formatMoney(amount)}%12s")

  // 5. overloading: same name, different parameter types
  def describe(amount: BigDecimal): String = s"an amount of ${formatMoney(amount)}"
  def describe(count: Int): String = s"$count transactions"

  def main(args: Array[String]): Unit = {
    val balance = BigDecimal("2400.00")
    printLine("Monthly interest", interest(balance, BigDecimal("0.03")))
    printLine("Fee on £20.00", fee(BigDecimal("20.00")))
    printLine("Fee on £400.00", fee(BigDecimal("400.00")))
    println(formatMoney(BigDecimal("99.5")))
    println(formatMoney(BigDecimal("99.5"), "€"))
    println(formatMoney(currency = "$", amount = BigDecimal("12")))   // named arguments, any order
    println(describe(BigDecimal("7.25")))
    println(describe(7))
  }
}
