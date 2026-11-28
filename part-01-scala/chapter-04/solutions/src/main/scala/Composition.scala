// Composition: build objects from parts, instead of deep inheritance trees.
trait InterestPolicy { def monthly(balance: BigDecimal): BigDecimal }
object NoInterest extends InterestPolicy { def monthly(b: BigDecimal) = BigDecimal("0.00") }
case class FixedRate(annual: BigDecimal) extends InterestPolicy {
  def monthly(b: BigDecimal) = (b * annual / 12).setScale(2, BigDecimal.RoundingMode.HALF_UP)
}
case class TieredRate(threshold: BigDecimal, low: BigDecimal, high: BigDecimal) extends InterestPolicy {
  def monthly(b: BigDecimal) = (if (b > threshold) b * high / 12 else b * low / 12).setScale(2, BigDecimal.RoundingMode.HALF_UP)
}

case class Product(name: String, interest: InterestPolicy, monthlyFee: BigDecimal)   // HAS-A policy

object Composition {
  def main(args: Array[String]): Unit = {
    val products = List(Product("Everyday", NoInterest, BigDecimal("2.00")),
                        Product("Saver", FixedRate(BigDecimal("0.04")), BigDecimal("0.00")),
                        Product("Saver Plus", TieredRate(BigDecimal(5000), BigDecimal("0.02"), BigDecimal("0.05")), BigDecimal("0.00")))
    for (bal <- List(BigDecimal(1000), BigDecimal(8000)); p <- products)
      println(f"${p.name}%-11s on £$bal%5s: interest £${p.interest.monthly(bal)}%6s, fee £${p.monthlyFee}%4s")
  }
}
