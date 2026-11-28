// Guided exercise 3 (solution): clean one messy line of text.
object CleanLine {
  def main(args: Array[String]): Unit = {
    val raw = "  ORD-2026-000417 ;  london ;  3 "
    val parts = raw.split(";")
    println(s"pieces: ${parts.length}")
    val orderId  = parts(0).trim
    val city     = parts(1).trim.capitalize
    val quantity = parts(2).trim.toInt
    println(s"order id: [$orderId]")
    println(s"city:     [$city]")
    println(s"quantity + 1 = ${quantity + 1}")
    println(f"$orderId%-18s|$city%-10s|$quantity%3d|")
  }
}
