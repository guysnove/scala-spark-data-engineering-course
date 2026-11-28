// Exceptions: throw, catch, finally — and when to use them.
import scala.io.Source
import scala.util.Using

object Exceptions {
  class LimitExceeded(val account: String, val limit: BigDecimal) extends RuntimeException(s"$account exceeded its limit of $limit")

  def withdraw(account: String, balance: BigDecimal, amount: BigDecimal): BigDecimal = {
    if (amount > balance + 200) throw new LimitExceeded(account, 200)
    balance - amount
  }

  def main(args: Array[String]): Unit = {
    try {
      println(withdraw("NW-1001", 100, 250))
      println(withdraw("NW-1001", 100, 500))
      println("never printed")
    } catch {
      case e: LimitExceeded => println(s"caught: ${e.getMessage} (account ${e.account})")
    } finally {
      println("finally: always runs, error or not")
    }

    val result = try "42".toInt * 2 catch { case _: NumberFormatException => -1 }     // try is an expression
    println(s"try as an expression: $result")

    // Using: open a resource, use it, and ALWAYS close it. Returns a Try.
    println(Using(Source.fromFile("build.sbt"))(_.getLines().size).map(n => s"build.sbt has $n lines"))
    println(Using(Source.fromFile("missing.csv"))(_.getLines().size))
  }
}
