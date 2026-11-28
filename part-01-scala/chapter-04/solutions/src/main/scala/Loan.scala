// Guided 1: a Loan class whose outstanding amount is private and only changes through checked methods.
import scala.math.BigDecimal.RoundingMode

class Loan(val borrower: String, principal: BigDecimal, val annualRate: BigDecimal) {
  require(principal > 0, s"principal must be positive, got $principal")
  require(annualRate >= 0 && annualRate < 1, s"rate must be between 0 and 1, got $annualRate")

  private var outstanding: BigDecimal = principal

  def owed: BigDecimal = outstanding

  def monthEnd(): Unit =
    outstanding = (outstanding + outstanding * annualRate / 12).setScale(2, RoundingMode.HALF_UP)

  def repay(amount: BigDecimal): Boolean =
    if (amount > 0 && amount <= outstanding) { outstanding -= amount; true } else false

  override def toString = s"Loan($borrower, owed £$outstanding)"
}

object LoanDemo {
  def main(args: Array[String]): Unit = {
    val loan = new Loan("Amara Okafor", BigDecimal("1000.00"), BigDecimal("0.06"))
    for (month <- 1 to 3) {
      loan.monthEnd()
      val ok = loan.repay(BigDecimal("200.00"))
      println(f"month $month: repaid £200 ($ok), owed £${loan.owed}%8s")
    }
    println(s"repay £5000? ${loan.repay(BigDecimal("5000"))}")
    println(loan)
    try new Loan("Ben Hughes", BigDecimal(0), BigDecimal("0.06"))
    catch { case e: IllegalArgumentException => println(s"Refused: ${e.getMessage}") }
  }
}
