// Repeating work: while loops, for loops, ranges and for-yield.
object Loops {
  def main(args: Array[String]): Unit = {
    // 1. while: repeat as long as a condition is true
    var balance = 1000.0
    var month = 0
    while (balance < 1100.0) {
      balance = balance * 1.02           // 2% interest per month
      month += 1
    }
    println(f"while: after $month months the balance is $balance%.2f")

    // 2. for over a range
    for (i <- 1 to 3) println(s"for 1 to 3: i = $i")
    for (i <- 0 until 3) println(s"for 0 until 3: i = $i")
    for (i <- 10 to 0 by -5) println(s"for 10 to 0 by -5: i = $i")

    // 3. for over a list
    val amounts = List(25.0, 140.0, 9.99)
    var total = 0.0
    for (a <- amounts) total += a
    println(f"total of the list: $total%.2f")

    // 4. nested loops: a small table
    for (row <- 1 to 3) {
      var line = ""
      for (col <- 1 to 4) line += f"${row * col}%4d"
      println(line)
    }

    // 5. for-yield: build a new list from an old one
    val withFee = for (a <- amounts) yield a + 0.50
    println(s"with a 0.50 fee each: $withFee")

    // 6. a filter inside for
    val large = for (a <- amounts if a > 20) yield a
    println(s"amounts over 20: $large")
  }
}
