// Arrays: fixed size, fast access by position, and MUTABLE.
object Arrays {
  def main(args: Array[String]): Unit = {
    val amounts = Array(72.40, 300.00, 49.99, 1240.00)      // an Array[Double]
    println(s"length ${amounts.length}, first ${amounts(0)}, last ${amounts(amounts.length - 1)}")
    amounts(1) = 350.00                                     // change one element in place
    println(s"after amounts(1) = 350.0: ${amounts.mkString(", ")}")
    println(s"printed directly: $amounts")                  // Java arrays print badly
    val empty = new Array[Int](3)                            // three zeros
    println(s"new Array[Int](3): ${empty.mkString("[", ", ", "]")}")
    try println(amounts(4)) catch { case e: ArrayIndexOutOfBoundsException => println(s"amounts(4): ${e.getMessage}") }
  }
}
