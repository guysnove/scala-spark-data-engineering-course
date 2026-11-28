// Type inference: the compiler works out the types for you.
object Inference {
  def main(args: Array[String]): Unit = {
    val count = 3                 // Int
    val big = 3L                  // Long
    val price = 2.50              // Double
    val label = "total"           // String
    val total = count * price     // Int * Double = Double
    val exact: BigDecimal = 2.50  // write the type when you want a different one
    println(s"$label = $total, exact = $exact")
    println(s"types: ${count.getClass}, ${big.getClass}, ${price.getClass}, ${total.getClass}")
  }
}
