// Option, Try and Either: three ways to say "this might not work", as values.
import scala.util.{Try, Success, Failure}

object OptionTryEither {
  // Option: a value might be missing. No reason given.
  val rates = Map("GBP" -> BigDecimal(1), "EUR" -> BigDecimal("0.86"))
  def rate(ccy: String): Option[BigDecimal] = rates.get(ccy)

  // Try: something might throw an exception. Success(value) or Failure(exception).
  def parseAmount(s: String): Try[BigDecimal] = Try(BigDecimal(s))

  // Either: Left(error) or Right(value). The error can be any type you like.
  def validate(s: String): Either[String, BigDecimal] =
    parseAmount(s) match {
      case Failure(_)            => Left(s"'$s' is not a number")
      case Success(a) if a <= 0  => Left(s"$a must be positive")
      case Success(a)            => Right(a)
    }

  def main(args: Array[String]): Unit = {
    println(s"Option: ${rate("EUR")} ${rate("JPY")} ${rate("JPY").getOrElse(BigDecimal(0))} ${rate("EUR").map(_ * 100)}")
    println(s"Try:    ${parseAmount("12.50")} ${parseAmount("12,50")}")
    println(s"        recover: ${parseAmount("abc").recover { case _: NumberFormatException => BigDecimal(0) }}")
    println(s"        toOption: ${parseAmount("abc").toOption}")
    for (s <- List("72.40", "-5", "abc")) println(s"Either: validate($s) = ${validate(s)}")
    println(s"        map on Right: ${validate("10").map(_ * 2)}; map on Left: ${validate("x").map(_ * 2)}")
    println(s"        fold: ${validate("x").fold(err => s"ERROR $err", ok => s"OK $ok")}")
  }
}
