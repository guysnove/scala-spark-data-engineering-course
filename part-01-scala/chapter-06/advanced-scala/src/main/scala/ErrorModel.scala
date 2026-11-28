// Error modelling: describe what can go wrong as a sealed trait, then return Either.
import java.time.LocalDate
import scala.util.Try

object ErrorModel {
  sealed trait LineError { def line: Int; def message: String }
  case class WrongFieldCount(line: Int, found: Int) extends LineError { def message = s"expected 4 fields, found $found" }
  case class BadDate(line: Int, text: String)       extends LineError { def message = s"'$text' is not a date" }
  case class BadAmount(line: Int, text: String)     extends LineError { def message = s"'$text' is not a positive amount" }

  case class Tx(id: String, date: LocalDate, account: String, amount: BigDecimal)

  def parse(line: Int, text: String): Either[LineError, Tx] = {
    val f = text.split(",", -1)
    for {
      _      <- Either.cond(f.length == 4, (), WrongFieldCount(line, f.length))
      date   <- Try(LocalDate.parse(f(1))).toEither.left.map(_ => BadDate(line, f(1)))
      amount <- Try(BigDecimal(f(3))).toOption.filter(_ > 0).toRight(BadAmount(line, f(3)))
    } yield Tx(f(0), date, f(2), amount)
  }

  def main(args: Array[String]): Unit = {
    val input = List("T1,2026-11-02,NW-1001,50.00", "T2,2026-11-31,NW-1001,20.00", "T3,2026-11-03,NW-2001,-4", "T4,2026-11-04,NW-2001", "T5,2026-11-05,NW-3001,12.5")
    val results = input.zipWithIndex.map { case (t, i) => parse(i + 1, t) }
    val (errors, txs) = results.partitionMap(identity)           // Lefts one side, Rights the other
    println(s"${txs.size} valid: ${txs.map(_.id)}")
    errors.foreach {
      case e: WrongFieldCount => println(s"  line ${e.line}: ${e.message}  (structure problem)")
      case e                  => println(s"  line ${e.line}: ${e.message}")
    }
    println(s"errors by kind: ${errors.groupMapReduce(_.getClass.getSimpleName)(_ => 1)(_ + _)}")
  }
}
