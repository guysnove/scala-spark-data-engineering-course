// Chapter 1: a first look at source code. You'll write programs like this yourself in Chapter 2.
object Hello {
  def main(args: Array[String]): Unit = {
    val orders = 7
    val pricePerOrder = 12
    val total = orders * pricePerOrder
    println(s"7 orders at 12 each: $total")
  }
}
