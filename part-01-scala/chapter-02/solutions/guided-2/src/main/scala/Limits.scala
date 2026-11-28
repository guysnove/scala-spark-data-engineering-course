// Guided exercise 2 (solution): where Int runs out.
object Limits {
  def main(args: Array[String]): Unit = {
    val secondsPerYear = 60 * 60 * 24 * 365            // 31,536,000: fits easily in an Int
    val millisPerYear  = 1000 * 60 * 60 * 24 * 365     // 31,536,000,000: too big — overflows silently
    val millisFixed    = 1000L * 60 * 60 * 24 * 365    // the first number is a Long, so every step is Long
    println(s"seconds per year:          $secondsPerYear")
    println(s"millis per year (Int):     $millisPerYear")
    println(s"millis per year (Long):    $millisFixed")
    println(s"Int.MaxValue for comparison: ${Int.MaxValue}")
  }
}
