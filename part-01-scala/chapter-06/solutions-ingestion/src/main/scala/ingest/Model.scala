// Chapter 6 project: an asynchronous ingestion application with validation, error reporting and safe failure handling.
package ingest

import java.time.LocalDate

sealed trait Kind
object Kind {
  case object Deposit extends Kind; case object Payment extends Kind; case object Withdrawal extends Kind
  def parse(s: String): Option[Kind] = s match {
    case "DEPOSIT" => Some(Deposit); case "PAYMENT" => Some(Payment); case "WITHDRAWAL" => Some(Withdrawal); case _ => None
  }
}

case class Transaction(id: String, date: LocalDate, account: String, kind: Kind, amount: BigDecimal, file: String, line: Int)

/** Everything that can go wrong, as data. The compiler checks that every report handles every case. */
sealed trait IngestError { def file: String }
case class FileUnreadable(file: String, reason: String)                       extends IngestError
case class WrongFieldCount(file: String, line: Int, found: Int)               extends IngestError
case class MissingField(file: String, line: Int, field: String)               extends IngestError
case class BadDate(file: String, line: Int, text: String)                     extends IngestError
case class BadAmount(file: String, line: Int, text: String)                   extends IngestError
case class UnknownType(file: String, line: Int, text: String)                 extends IngestError
case class DuplicateId(file: String, line: Int, id: String, firstSeen: String) extends IngestError

case class LargeAmount(file: String, line: Int, amount: BigDecimal)       extends IngestError   // Guided 4

case class FileResult(file: String, lines: Int, parsed: List[Either[IngestError, Transaction]])
