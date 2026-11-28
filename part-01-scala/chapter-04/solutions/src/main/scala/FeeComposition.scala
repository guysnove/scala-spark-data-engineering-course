// Guided 4: compose a fee policy — a policy that wraps another policy (uses FeePolicy, FlatFee, PercentFee from Traits.scala).
case class CappedFee(inner: FeePolicy, cap: BigDecimal) extends FeePolicy {
  def feeFor(amount: BigDecimal): BigDecimal = inner.feeFor(amount).min(cap).setScale(2)   // setScale: the cap 10 would otherwise print as "10", not "10.00"
}

case class FeeProduct(name: String, interest: InterestPolicy, feePolicy: FeePolicy)   // has an interest policy AND a fee policy

object FeeComposition {
  def main(args: Array[String]): Unit = {
    val policies = List("FlatFee" -> FlatFee, "PercentFee" -> PercentFee, "CappedFee(PercentFee, 10)" -> CappedFee(PercentFee, BigDecimal(10)))
    for ((label, p) <- policies; amount <- List(BigDecimal(50), BigDecimal(5000)))
      println(f"$label%-26s on £$amount%5s: fee £${p.feeFor(amount)}%6s")
    val premium = FeeProduct("Premium Saver", FixedRate(BigDecimal("0.04")), CappedFee(PercentFee, BigDecimal(10)))
    println(s"${premium.name}: interest on £8000 = £${premium.interest.monthly(BigDecimal(8000))}, fee on £5000 = £${premium.feePolicy.feeFor(BigDecimal(5000))}")
  }
}
