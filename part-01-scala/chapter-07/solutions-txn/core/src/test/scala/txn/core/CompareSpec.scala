package txn.core

import org.scalatest.funsuite.AnyFunSuite
import org.scalatest.matchers.should.Matchers

class CompareSpec extends AnyFunSuite with Matchers {
  test("changes include categories that appear in only one month") {
    val r = Compare.byCategory(
      Map("RENT" -> BigDecimal(1000), "CASH"   -> BigDecimal(100)),
      Map("RENT" -> BigDecimal(1100), "TRAVEL" -> BigDecimal(50))
    )
    r.map(c => (c.category, c.percent)) shouldBe List(
      ("CASH", Some(BigDecimal("-100.0"))),
      ("RENT", Some(BigDecimal("10.0"))),
      ("TRAVEL", None)
    )
  }
  test("spending is read from a previous accepted.csv, ignoring deposits") {
    Compare.spendingFromAccepted(
      List(
        "header",
        "T1,2026-10-01,A,DEPOSIT,SALARY,100",
        "T2,2026-10-02,A,PAYMENT,RENT,40",
        "T3,2026-10-03,B,PAYMENT,RENT,2"
      )
    ) shouldBe
      Map("RENT" -> BigDecimal(42))
  }
}
