// Lazy evaluation: compute a value only when (and if) it is needed.
object Lazy {
  def expensive(name: String): Int = { println(s"    computing $name"); 42 }

  def main(args: Array[String]): Unit = {
    println("1. val vs lazy val")
    val now = expensive("val")
    lazy val later = expensive("lazy val")
    println("  defined both; now using later twice:")
    println(s"  later = $later, again $later")

    println("2. strict List vs view")
    val strict = (1 to 5).toList.map { n => println(s"    map $n"); n * 10 }.take(2)
    println(s"  strict result $strict")
    val lazyView = (1 to 5).view.map { n => println(s"    map $n"); n * 10 }.take(2)
    println(s"  view result ${lazyView.toList}")

    println("3. LazyList: an infinite sequence, computed on demand")
    val months = LazyList.iterate(BigDecimal("1000.00"))(b => (b * BigDecimal("1.004")).setScale(2, BigDecimal.RoundingMode.HALF_UP))
    println(s"  first 4 balances: ${months.take(4).toList}")
    println(s"  first month above £1,040: ${months.indexWhere(_ > 1040)}")
  }
}
