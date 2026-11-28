// Chapter 1: why money must not be stored as a floating-point number (Double).
object Money {
  def main(args: Array[String]): Unit = {
    val a = 0.1; val b = 0.2
    println(s"Double:     0.1 + 0.2 = ${a + b}")
    println(s"Equal to 0.3?           ${a + b == 0.3}")
    val tenPence = 0.10
    val total = (1 to 1000000).foldLeft(0.0)((sum, _) => sum + tenPence)
    println(s"A million 10p sales as Double:     £$total")
    val exact = (1 to 1000000).foldLeft(BigDecimal(0))((sum, _) => sum + BigDecimal("0.10"))
    println(s"A million 10p sales as BigDecimal: £$exact")
  }
}
