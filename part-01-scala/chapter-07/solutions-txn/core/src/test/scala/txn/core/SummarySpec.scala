package txn.core

import java.time.{LocalDate, YearMonth}
import org.scalatest.funsuite.AnyFunSuite
import org.scalatest.matchers.should.Matchers

class SummarySpec extends AnyFunSuite with Matchers {
  test("closing = opening + money in - money out - fees, for every account") {
    val settings = RuleSettings(BigDecimal(5000), Set.empty, Map(Segment.Standard -> BigDecimal(500)), BigDecimal(15))
    val accounts =
      List(Account("A", "a", Segment.Standard, BigDecimal(50)), Account("B", "b", Segment.Standard, BigDecimal(0)))
    val txs = List(
      ("1", "A", Kind.Payment, "80"),
      ("2", "B", Kind.Deposit, "200"),
      ("3", "A", Kind.Deposit, "40"),
      ("4", "B", Kind.Withdrawal, "60")
    )
      .map { case (id, acc, k, amt) =>
        Transaction(id, LocalDate.of(2026, 11, id.toInt), acc, k, "MISC", BigDecimal(amt))
      }
    val o = Processor.run(accounts, txs, settings, YearMonth.of(2026, 11))
    for (s <- Summary.accounts(accounts, o)) (s.opening + s.moneyIn - s.moneyOut - s.fees) shouldBe s.closing
  }
}
