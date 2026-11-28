// Comparison operators and Boolean expressions.
object Comparisons {
  def main(args: Array[String]): Unit = {
    val hours = 42.0
    val isSalaried = false
    println(s"hours > 40:  ${hours > 40}")
    println(s"hours == 40: ${hours == 40}")
    println(s"hours != 40: ${hours != 40}")
    println(s"hours <= 40: ${hours <= 40}")

    val getsOvertime = hours > 40 && !isSalaried       // AND, NOT
    val needsReview  = hours > 60 || hours < 0         // OR
    println(s"gets overtime: $getsOvertime")
    println(s"needs review:  $needsReview")

    val a = "pay" + "roll"
    println(s"a == \"payroll\": ${a == "payroll"}")  // Scala's == compares contents
  }
}
