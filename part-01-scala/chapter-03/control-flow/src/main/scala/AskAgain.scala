// Fixing Chapter 2's crash: check the input, and ask again until it's valid.
import scala.io.StdIn

object AskAgain {
  def readHours(prompt: String): Double = {
    var result = -1.0
    while (result < 0) {
      print(prompt)
      val text = StdIn.readLine().trim
      text.toDoubleOption match {
        case Some(h) if h >= 0 && h <= 100 => result = h
        case Some(h)                        => println(s"  $h is not a believable number of hours (0 to 100). Try again.")
        case None                           => println(s"  \"$text\" is not a number. Try again.")
      }
    }
    result
  }

  def main(args: Array[String]): Unit = {
    val hours = readHours("Hours worked this week: ")
    println(s"Thank you: $hours hours recorded.")
  }
}
