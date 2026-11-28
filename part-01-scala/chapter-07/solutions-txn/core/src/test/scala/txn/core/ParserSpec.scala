package txn.core

import java.time.LocalDate
import org.scalatest.funsuite.AnyFunSuite
import org.scalatest.matchers.should.Matchers

class ParserSpec extends AnyFunSuite with Matchers {
  test("a valid line becomes a Transaction") {
    Parser.transaction(2, "T1,2026-11-03,NW-1001,PAYMENT,groceries,72.40") shouldBe
      Right(Transaction("T1", LocalDate.of(2026, 11, 3), "NW-1001", Kind.Payment, "GROCERIES", BigDecimal("72.40")))
  }

  test("type names are case-insensitive") {
    Parser.transaction(2, "T1,2026-11-03,NW-1001,deposit,SALARY,10").map(_.kind) shouldBe Right(Kind.Deposit)
  }

  test("a wrong number of fields is reported with the line number") {
    Parser.transaction(7, "T1,2026-11-03,NW-1001,PAYMENT,RENT,12,50") shouldBe Left(ParseError.WrongFieldCount(7, 7))
  }

  test("an impossible date is a BadDate") {
    Parser.transaction(3, "T1,2026-11-31,NW-1001,PAYMENT,RENT,10") shouldBe Left(ParseError.BadDate(3, "2026-11-31"))
  }

  test("zero, negative and non-numeric amounts are rejected") {
    for (bad <- List("0", "-5", "abc", ""))
      Parser
        .transaction(4, s"T1,2026-11-03,NW-1001,PAYMENT,RENT,$bad")
        .left
        .map(_.getClass.getSimpleName) should matchPattern { case Left("BadAmount") =>
      }
  }

  test("an empty account is a MissingField") {
    Parser.transaction(5, "T1,2026-11-03,,PAYMENT,RENT,10") shouldBe Left(ParseError.MissingField(5, "account"))
  }
}
