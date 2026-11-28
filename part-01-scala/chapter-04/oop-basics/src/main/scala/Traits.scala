// Traits: small, reusable pieces of behaviour that classes can mix in.
trait Named {
  def name: String
  def label: String = name.toUpperCase                      // a concrete method that uses an abstract one
}
trait Auditable {
  private var log = List[String]()
  def record(event: String): Unit = log = log :+ event
  def history: List[String] = log
}
trait FeePolicy {
  def feeFor(amount: BigDecimal): BigDecimal
}
object FlatFee extends FeePolicy { def feeFor(amount: BigDecimal) = BigDecimal("1.00") }
object PercentFee extends FeePolicy { def feeFor(amount: BigDecimal) = (amount * BigDecimal("0.01")).setScale(2, BigDecimal.RoundingMode.HALF_UP) }

class Branch(val name: String) extends Named with Auditable  // one class, two traits

object Traits {
  def main(args: Array[String]): Unit = {
    val b = new Branch("Cardiff Bay")
    b.record("opened at 09:00"); b.record("cash delivered")
    println(s"${b.label}: ${b.history}")
    for (p <- List(FlatFee, PercentFee)) println(s"${p.getClass.getSimpleName.stripSuffix("$")}: fee on £250 = ${p.feeFor(BigDecimal(250))}")
  }
}
