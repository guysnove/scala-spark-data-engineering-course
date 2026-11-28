// Recursion: a function that calls itself on a smaller problem.
import scala.annotation.tailrec

object Recursion {
  // n! = n x (n-1) x ... x 1
  def factorial(n: Int): BigInt =
    if (n <= 1) 1
    else n * factorial(n - 1)

  // the number of digits in a number, without converting it to text
  def digits(n: Long): Int =
    if (n < 10) 1
    else 1 + digits(n / 10)

  // compound interest, month by month, written recursively
  def grow(balance: BigDecimal, monthlyRate: BigDecimal, months: Int): BigDecimal =
    if (months == 0) balance
    else grow(balance * (1 + monthlyRate), monthlyRate, months - 1)

  // the same counting job, written two ways
  def countDown(n: Int): Int = if (n == 0) 0 else 1 + countDown(n - 1)

  @tailrec
  def countDownSafe(n: Int, acc: Int = 0): Int = if (n == 0) acc else countDownSafe(n - 1, acc + 1)

  def main(args: Array[String]): Unit = {
    println(s"5! = ${factorial(5)}")
    println(s"25! = ${factorial(25)}")
    println(s"digits(2026) = ${digits(2026)}")
    println(f"£1000 at 1%% a month for 12 months: £${grow(BigDecimal(1000), BigDecimal("0.01"), 12).setScale(2, BigDecimal.RoundingMode.HALF_UP)}")
    println(s"countDownSafe(1000000) = ${countDownSafe(1000000)}")
    println(s"countDown(1000000) = ${countDown(1000000)}")       // too deep: StackOverflowError
  }
}
