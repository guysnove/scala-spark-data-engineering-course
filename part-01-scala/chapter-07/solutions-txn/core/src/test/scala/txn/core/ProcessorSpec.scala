package txn.core

import java.time.{LocalDate, YearMonth}
import org.scalatest.funsuite.AnyFunSuite
import org.scalatest.matchers.should.Matchers

class ProcessorSpec extends AnyFunSuite with Matchers {
  val settings =
    RuleSettings(BigDecimal(5000), Set("GAMBLING"), Map(Segment.Standard -> BigDecimal(200)), BigDecimal(15))
  val amara = Account("NW-1001", "Amara Okafor", Segment.Standard, BigDecimal(100))
  val nov   = YearMonth.of(2026, 11)
  def tx(id: String, day: Int, kind: Kind, amount: String, account: String = "NW-1001") =
    Transaction(id, LocalDate.of(2026, 11, day), account, kind, "MISC", BigDecimal(amount))

  test("transactions are applied in date order, whatever the file order") {
    val o = Processor.run(
      List(amara),
      List(tx("T2", 5, Kind.Payment, "150"), tx("T1", 1, Kind.Deposit, "100")),
      settings,
      nov
    )
    o.accepted.map(_.id) shouldBe List("T1", "T2")
    o.balances("NW-1001") shouldBe BigDecimal(50)
  }

  test("going from credit into overdraft charges one fee") {
    val o =
      Processor.run(List(amara), List(tx("T1", 2, Kind.Payment, "150"), tx("T2", 3, Kind.Payment, "10")), settings, nov)
    o.fees.map(_.transactionId) shouldBe List("T1")
    o.balances("NW-1001") shouldBe BigDecimal(-75) // 100 - 150 - 15 fee - 10
  }

  test("duplicates, unknown accounts and other months are rejected, not dropped") {
    val o = Processor.run(
      List(amara),
      List(
        tx("T1", 2, Kind.Deposit, "1"),
        tx("T1", 3, Kind.Deposit, "1"),
        tx("T3", 3, Kind.Deposit, "1", "NW-9"),
        tx("T4", 1, Kind.Deposit, "1").copy(date = LocalDate.of(2026, 10, 31))
      ),
      settings,
      nov
    )
    o.accepted.map(_.id) shouldBe List("T1")
    o.rejected.map(_.violation.getClass.getSimpleName).sorted shouldBe List(
      "DuplicateId",
      "OutOfPeriod",
      "UnknownAccount"
    )
  }

  test("every input transaction is either accepted or rejected") {
    val txs = (1 to 20).toList.map(i =>
      tx(s"T$i", (i % 28) + 1, if (i % 3 == 0) Kind.Deposit else Kind.Payment, (i * 13).toString)
    )
    val o = Processor.run(List(amara), txs, settings, nov)
    (o.accepted.size + o.rejected.size) shouldBe txs.size
  }
}
