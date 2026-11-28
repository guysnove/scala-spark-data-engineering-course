package txn.core

import java.time.LocalDate
import org.scalatest.funsuite.AnyFunSuite
import org.scalatest.matchers.should.Matchers

class RulesSpec extends AnyFunSuite with Matchers {
  val settings = RuleSettings(
    BigDecimal(5000),
    Set("GAMBLING"),
    Map(Segment.Standard -> BigDecimal(200), Segment.Student -> BigDecimal(100)),
    BigDecimal(15)
  )
  val student = Account("NW-2001", "Ben Hughes", Segment.Student, BigDecimal(40))
  def pay(amount: String, category: String = "TRAVEL") =
    Transaction("T1", LocalDate.of(2026, 11, 5), "NW-2001", Kind.Payment, category, BigDecimal(amount))

  test("a student may go overdrawn down to exactly the limit") {
    Rules.overdraft(settings)(pay("140.00"), BigDecimal(40), student) shouldBe Right(())
  }

  test("one penny beyond the limit is rejected") {
    Rules.overdraft(settings)(pay("140.01"), BigDecimal(40), student) shouldBe Left(
      Violation.Overdraft(BigDecimal("-100.01"), BigDecimal(100))
    )
  }

  test("deposits are never blocked by the overdraft rule") {
    Rules.overdraft(settings)(pay("9999").copy(kind = Kind.Deposit), BigDecimal(-100), student) shouldBe Right(())
  }

  test("the first violation wins") {
    val t = pay("6000", "GAMBLING")
    Rules.check(Rules.all(settings), t, BigDecimal(0), student) shouldBe Left(
      Violation.OverLimit(BigDecimal(6000), BigDecimal(5000))
    )
  }

  test("blocked categories are rejected") {
    Rules.blockedCategories(settings)(pay("10", "GAMBLING"), BigDecimal(100), student) shouldBe Left(
      Violation.BlockedCategory("GAMBLING")
    )
  }

  test("Guided 1: cash withdrawals up to the limit pass, one penny more is rejected") {
    val cash = (a: String) => pay(a).copy(kind = Kind.Withdrawal, category = "CASH")
    Rules.cashLimit(settings)(cash("300.00"), BigDecimal(1000), student) shouldBe Right(())
    Rules.cashLimit(settings)(cash("300.01"), BigDecimal(1000), student) shouldBe Left(
      Violation.CashLimit(BigDecimal("300.01"), BigDecimal(300))
    )
  }

  test("Independent B: 200,000 transactions are processed in under 5 seconds") {
    import java.time.YearMonth
    val accounts = List(Account("NW-1001", "a", Segment.Premium, BigDecimal(1000000)))
    val txs = (1 to 200000).toList.map(i =>
      Transaction(
        s"P$i",
        LocalDate.of(2026, 11, 1 + i % 30),
        "NW-1001",
        if (i % 10 == 0) Kind.Deposit else Kind.Payment,
        "MISC",
        BigDecimal(i % 500 + 1)
      )
    )
    val t0 = System.nanoTime()
    val o = Processor.run(
      accounts,
      txs,
      settings.copy(overdraftLimits = Map(Segment.Premium -> BigDecimal(1000000))),
      YearMonth.of(2026, 11)
    )
    val seconds = (System.nanoTime() - t0) / 1e9
    info(f"processed ${o.accepted.size + o.rejected.size} transactions in $seconds%.2f s")
    seconds should be < 5.0
  }
}
