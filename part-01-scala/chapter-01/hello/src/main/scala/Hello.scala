// Chapter 1: a first look at source code. You'll write programs like this yourself in Chapter 2.
object Hello {
  def main(args: Array[String]): Unit = {
    val orders = 3
    val pricePerOrder = 25
    val total = orders * pricePerOrder
    println(s"3 orders at 25 each: $total")
  }
}
