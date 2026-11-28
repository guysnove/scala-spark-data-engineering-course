// Reading input from the keyboard.
import scala.io.StdIn

object Greeter {
  def main(args: Array[String]): Unit = {
    print("What is your name? ")
    val name = StdIn.readLine()
    print("How many hours did you work this week? ")
    val hours = StdIn.readLine().toDouble      // text -> number; fails on bad input
    println(s"Thanks, $name. You worked $hours hours.")
  }
}
