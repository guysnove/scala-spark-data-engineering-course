// Guided 2 (solution): a savings plan, with while and with for.
import scala.math.BigDecimal.RoundingMode

object SavingsPlan {
  val deposit = BigDecimal("300.00")
  val monthlyRate = BigDecimal("0.005")
  def interestOn(balance: BigDecimal): BigDecimal = (balance * monthlyRate).setScale(2, RoundingMode.HALF_UP)

  def main(args: Array[String]): Unit = {
    var balance = BigDecimal("0.00")
    var month = 0
    while (balance < 5000) {
      month += 1
      val interest = interestOn(balance)
      balance = balance + interest + deposit
      println(f"month $month%2d  interest ${interest}%6s  deposit $deposit  balance ${balance}%8s")
    }
    println(s"while: £5,000 reached after $month months")

    var b = BigDecimal("0.00")
    for (m <- 1 to 24) b = b + interestOn(b) + deposit
    println(s"for: after 24 months the balance is £$b")
  }
}
