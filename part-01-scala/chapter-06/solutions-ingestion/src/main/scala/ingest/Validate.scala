// Safe parsing: each check returns Either; a for-comprehension stops at the first problem.
package ingest

import java.time.LocalDate
import scala.util.Try

object Validate {
  def field(file: String, line: Int, name: String, value: String): Either[IngestError, String] =
    if (value.trim.isEmpty) Left(MissingField(file, line, name)) else Right(value.trim)

  def line(file: String, n: Int, text: String): Either[IngestError, Transaction] = {
    val f = text.split(",", -1)
    for {
      _       <- Either.cond(f.length == 5, (), WrongFieldCount(file, n, f.length))
      id      <- field(file, n, "id", f(0))
      dateTxt <- field(file, n, "date", f(1))
      date    <- Try(LocalDate.parse(dateTxt)).toEither.left.map(_ => BadDate(file, n, dateTxt))
      account <- field(file, n, "account", f(2))
      kind    <- Kind.parse(f(3)).toRight(UnknownType(file, n, f(3)))
      amount  <- Try(BigDecimal(f(4))).toOption.filter(_ > 0).toRight(BadAmount(file, n, f(4)))
      _       <- Either.cond(amount <= 5000, (), LargeAmount(file, n, amount))       // Guided 4
    } yield Transaction(id, date, account, kind, amount, file, n)
  }

  /** Duplicates are a cross-file rule: fold over all records, remembering where each id was first seen. */
  def removeDuplicates(txs: List[Transaction]): (List[Transaction], List[IngestError]) = {
    val (_, kept, dups) = txs.foldLeft((Map.empty[String, String], List.empty[Transaction], List.empty[IngestError])) {
      case ((seen, keep, errs), t) => seen.get(t.id) match {
        case Some(where) => (seen, keep, DuplicateId(t.file, t.line, t.id, where) :: errs)
        case None        => (seen + (t.id -> s"${t.file}:${t.line}"), t :: keep, errs)
      }
    }
    (kept.reverse, dups.reverse)
  }
}
