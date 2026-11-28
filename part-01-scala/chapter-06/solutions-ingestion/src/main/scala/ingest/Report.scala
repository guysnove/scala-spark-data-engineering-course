// Reporting: a type class turns each error into readable text; writing files happens only here, at the edge.
package ingest

import java.io.PrintWriter
import scala.util.Using

trait Describe[A] { def describe(a: A): String }
object Describe {
  implicit val errors: Describe[IngestError] = {
    case FileUnreadable(f, why)         => s"$f: file could not be read ($why)"
    case WrongFieldCount(f, l, n)       => s"$f:$l: expected 5 fields, found $n"
    case MissingField(f, l, name)       => s"$f:$l: missing $name"
    case BadDate(f, l, t)               => s"$f:$l: '$t' is not a valid date"
    case BadAmount(f, l, t)             => s"$f:$l: '$t' is not a positive amount"
    case UnknownType(f, l, t)           => s"$f:$l: unknown type '$t'"
    case DuplicateId(f, l, id, first)   => s"$f:$l: duplicate id $id (first seen at $first)"
    case LargeAmount(f, l, a)           => s"$f:$l: £$a is above the £5,000 limit"
  }
}

object Report {
  def describe[A](a: A)(implicit d: Describe[A]): String = d.describe(a)

  def writeLines(path: String, header: String, lines: List[String]): Unit =
    Using(new PrintWriter(path, "UTF-8")) { w => w.println(header); lines.foreach(w.println) }.get

  def csv(t: Transaction): String = s"${t.id},${t.date},${t.account},${t.kind.toString.toUpperCase},${t.amount},${t.file}"
}
