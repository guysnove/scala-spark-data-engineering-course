// Arithmetic operators, precedence and rounding money.
import scala.math.BigDecimal.RoundingMode

object Arithmetic {
  def main(args: Array[String]): Unit = {
    println(s"10 + 3 = ${10 + 3}")
    println(s"10 - 3 = ${10 - 3}")
    println(s"10 * 3 = ${10 * 3}")
    println(s"10 / 3 = ${10 / 3}")        // Int division drops the fraction
    println(s"10 % 3 = ${10 % 3}")        // remainder
    println(s"10.0 / 3 = ${10.0 / 3}")
    println(s"2 + 3 * 4 = ${2 + 3 * 4}")      // * before +
    println(s"(2 + 3) * 4 = ${(2 + 3) * 4}")
    println(s"sqrt(2) = ${math.sqrt(2)}, max = ${math.max(4, 9)}, 2^10 = ${math.pow(2, 10)}")

    val gross = BigDecimal("1234.565")
    println(s"Rounded half-up: ${gross.setScale(2, RoundingMode.HALF_UP)}")
    println(s"Rounded half-even: ${gross.setScale(2, RoundingMode.HALF_EVEN)}")
    var balance = 100
    balance += 50      // the same as balance = balance + 50
    balance -= 30
    println(s"balance = $balance")
  }
}
