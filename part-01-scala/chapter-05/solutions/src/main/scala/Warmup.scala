// Guided 1: collections warm-up.
object Warmup {
  def main(args: Array[String]): Unit = {
    val amounts = List(72.40, 1240.00, 49.99, 610.00, 180.00, 49.99)
    val distinct = amounts.toSet
    println(s"distinct: $distinct (${distinct.size} of ${amounts.size})")
    println(s"largest first: ${amounts.sorted.reverse}")            // or amounts.sortBy(-_)
    val budgets = Map("RENT" -> 1300, "GROCERIES" -> 250, "TRAVEL" -> 150)
    println(s"TRAVEL budget ${budgets("TRAVEL")}; CASH budget ${budgets.getOrElse("CASH", 0)}")
    for ((name, balance) <- List("Amara", "Ben", "Chloe").zip(List(1517.50, 547.85, 11042.48))) println(f"$name%-6s $balance%9.2f")
  }
}
