// Guided 1 (solution): a fee schedule with match and guards.
import scala.math.BigDecimal.RoundingMode

object FeeSchedule {
  def fee(kind: String, amount: BigDecimal): BigDecimal = {
    val raw = kind match {
      case "DEPOSIT"                         => BigDecimal(0)
      case "WITHDRAWAL" if amount < 100      => BigDecimal("1.00")
      case "WITHDRAWAL"                      => BigDecimal("2.50")
      case "PAYMENT"                         => (amount * BigDecimal("0.005")).max(BigDecimal("0.20"))
      case _                                 => BigDecimal(0)
    }
    raw.setScale(2, RoundingMode.HALF_UP)
  }

  def main(args: Array[String]): Unit = {
    val cases = List(("DEPOSIT", "500"), ("WITHDRAWAL", "40"), ("WITHDRAWAL", "300"), ("PAYMENT", "12"), ("PAYMENT", "800"), ("REFUND", "10"))
    for ((kind, amount) <- cases) println(f"$kind%-11s ${amount}%6s -> fee ${fee(kind, BigDecimal(amount))}%5s")
  }
}
