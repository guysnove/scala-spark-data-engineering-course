// Optional, advanced: stackable traits. Each trait adjusts the result of the one "below" it.
trait Charge { def feeFor(amount: BigDecimal): BigDecimal }
class BasicCharge extends Charge { def feeFor(amount: BigDecimal) = (amount * BigDecimal("0.02")).setScale(2, BigDecimal.RoundingMode.HALF_UP) }

trait Capped extends Charge {
  abstract override def feeFor(amount: BigDecimal) = super.feeFor(amount).min(BigDecimal("5.00"))
}
trait Minimum extends Charge {
  abstract override def feeFor(amount: BigDecimal) = super.feeFor(amount).max(BigDecimal("0.50"))
}
trait Logged extends Charge {
  abstract override def feeFor(amount: BigDecimal) = { val f = super.feeFor(amount); println(s"    fee on £$amount = £$f"); f }
}

object Stackable {
  def main(args: Array[String]): Unit = {
    val fee = new BasicCharge with Minimum with Capped with Logged   // read right to left: Logged → Capped → Minimum → BasicCharge
    for (a <- List(BigDecimal(10), BigDecimal(100), BigDecimal(1000))) fee.feeFor(a)
  }
}
