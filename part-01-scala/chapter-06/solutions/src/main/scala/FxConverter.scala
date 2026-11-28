// Guided 1: a safe currency converter with an error ADT and a for-comprehension.
import scala.util.Try

object FxConverter {
  sealed trait FxError
  case class UnknownCurrency(code: String) extends FxError
  case class BadAmount(text: String) extends FxError

  val perGbp = Map("GBP" -> BigDecimal(1), "EUR" -> BigDecimal("0.86"), "USD" -> BigDecimal("0.79"))   // value of 1 unit in GBP

  def rate(code: String): Either[FxError, BigDecimal] = perGbp.get(code).toRight(UnknownCurrency(code))
  def amount(text: String): Either[FxError, BigDecimal] = Try(BigDecimal(text)).toOption.filter(_ >= 0).toRight(BadAmount(text))

  def convert(amountText: String, from: String, to: String): Either[FxError, BigDecimal] = for {
    a <- amount(amountText)
    f <- rate(from)
    t <- rate(to)
  } yield (a * f / t).setScale(2, BigDecimal.RoundingMode.HALF_UP)

  def main(args: Array[String]): Unit =
    for ((a, f, t) <- List(("100", "EUR", "GBP"), ("100", "GBP", "USD"), ("abc", "EUR", "GBP"), ("50", "JPY", "GBP")))
      println(s"$a $f -> $t: " + convert(a, f, t).fold(e => s"ERROR $e", v => s"$v $t"))
}
