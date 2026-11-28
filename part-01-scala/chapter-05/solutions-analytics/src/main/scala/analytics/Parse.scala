// Turning text into data. Every function here is pure: text in, Option out, nothing else happens.
package analytics

import java.time.LocalDate
import scala.util.Try

object Parse {
  def kind(text: String): Option[Kind] = text match {
    case "DEPOSIT"    => Some(Deposit)
    case "PAYMENT"    => Some(Payment)
    case "WITHDRAWAL" => Some(Withdrawal)
    case _            => None
  }

  def date(text: String): Option[LocalDate] = Try(LocalDate.parse(text)).toOption

  def amount(text: String): Option[BigDecimal] =
    Try(BigDecimal(text)).toOption.filter(_ > 0)                        // must be a number AND positive

  /** One CSV line -> Some(transaction), or None if anything is wrong. */
  def transaction(line: String): Option[Transaction] = {
    val f = line.split(",", -1).toList
    if (f.size != 7) None
    else for {                                                          // each step must succeed
      d <- date(f(1))
      k <- kind(f(3))
      a <- amount(f(6))
    } yield Transaction(f(0), d, f(2), k, f(4), f(5), a)
  }

  def account(line: String): Option[AccountInfo] = line.split(",").toList match {
    case List(n, owner, opening) => amount(opening).map(o => AccountInfo(n, owner, o))
    case _                       => None
  }
}
