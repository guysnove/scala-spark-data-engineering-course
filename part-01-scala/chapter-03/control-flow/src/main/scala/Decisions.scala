// if / else: choosing between alternatives. In Scala, if is an expression: it produces a value.
object Decisions {
  def main(args: Array[String]): Unit = {
    val balance = 120.00
    val withdrawal = 150.00

    // 1. if as a statement: do something, or not
    if (withdrawal > balance) {
      println("Warning: this withdrawal is larger than the balance")
    }

    // 2. if / else as an expression: the whole if produces a value
    val status = if (balance >= 0) "in credit" else "overdrawn"
    println(s"Account is $status")

    // 3. else if: more than two alternatives, checked from the top
    val score = 640
    val band =
      if (score >= 800) "excellent"
      else if (score >= 670) "good"
      else if (score >= 580) "fair"
      else "poor"
    println(s"Credit score $score is $band")

    // 4. combining conditions
    val isWeekend = true
    val amount = 900.00
    val needsReview = amount > 500 && isWeekend
    println(s"Needs review: $needsReview")
  }
}
