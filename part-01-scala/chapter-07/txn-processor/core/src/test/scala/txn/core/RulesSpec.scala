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
}
