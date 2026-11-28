package txn.core

import java.time.LocalDate
import scala.util.Try

/** CSV text -> typed values. Pure: no I/O. */
object Parser {
  private val Fields = 6

  def kind(line: Int, text: String): Either[ParseError, Kind] = text.trim.toUpperCase match {
    case "DEPOSIT"    => Right(Kind.Deposit)
    case "WITHDRAWAL" => Right(Kind.Withdrawal)
    case "PAYMENT"    => Right(Kind.Payment)
    case other        => Left(ParseError.UnknownKind(line, other))
  }

  def required(line: Int, name: String, text: String): Either[ParseError, String] =
    Option(text).map(_.trim).filter(_.nonEmpty).toRight(ParseError.MissingField(line, name))

  def transaction(line: Int, text: String): Either[ParseError, Transaction] = {
    val f = text.split(",", -1)
    for {
      _        <- Either.cond(f.length == Fields, (), ParseError.WrongFieldCount(line, f.length))
      id       <- required(line, "id", f(0))
      dateText <- required(line, "date", f(1))
      date     <- Try(LocalDate.parse(dateText)).toOption.toRight(ParseError.BadDate(line, dateText))
      account  <- required(line, "account", f(2))
      k        <- kind(line, f(3))
      category <- required(line, "category", f(4))
      amount   <- Try(BigDecimal(f(5).trim)).toOption.filter(_ > 0).toRight(ParseError.BadAmount(line, f(5)))
    } yield Transaction(id, date, account, k, category.toUpperCase, amount)
  }

  def account(text: String): Option[Account] = text.split(",", -1).map(_.trim).toList match {
    case List(n, owner, seg, opening) =>
      val segment = seg.toUpperCase match {
        case "STUDENT" => Segment.Student
        case "PREMIUM" => Segment.Premium
        case _         => Segment.Standard
      }
      Try(BigDecimal(opening)).toOption.map(Account(n, owner, segment, _))
    case _ => None
  }
}
