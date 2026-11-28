package txn.core

import java.time.YearMonth

final case class Rejection(transaction: Transaction, violation: Violation)
final case class Fee(account: String, transactionId: String, amount: BigDecimal)
final case class Outcome(
    balances: Map[String, BigDecimal],
    accepted: List[Transaction],
    rejected: List[Rejection],
    fees: List[Fee]
)

/** Applies transactions in date order to the accounts. Pure: the whole state travels through a foldLeft. */
object Processor {
  def run(accounts: List[Account], txs: List[Transaction], settings: RuleSettings, period: YearMonth): Outcome = {
    val byNumber = accounts.map(a => a.number -> a).toMap
    val rules    = Rules.all(settings)
    val start    = Outcome(accounts.map(a => a.number -> a.opening).toMap, Nil, Nil, Nil)
    val seenIds  = Set.empty[String]

    val (end, _) = txs.sortBy(t => (t.date.toEpochDay, t.id)).foldLeft((start, seenIds)) { case ((o, seen), t) =>
      val decision = for {
        account <- byNumber.get(t.account).toRight(Violation.UnknownAccount(t.account))
        _       <- Either.cond(!seen.contains(t.id), (), Violation.DuplicateId(t.id))
        _       <- Either.cond(YearMonth.from(t.date) == period, (), Violation.OutOfPeriod(t.date, period.toString))
        _       <- Rules.check(rules, t, o.balances(t.account), account)
      } yield account

      decision match {
        case Left(v) => (o.copy(rejected = Rejection(t, v) :: o.rejected), seen + t.id)
        case Right(_) =>
          val before = o.balances(t.account)
          val after  = before + t.signed
          val fee    = if (before >= 0 && after < 0) Some(Fee(t.account, t.id, settings.overdraftFee)) else None
          val bal    = after - fee.map(_.amount).getOrElse(BigDecimal(0))
          (
            o.copy(
              balances = o.balances.updated(t.account, bal),
              accepted = t :: o.accepted,
              fees = fee.toList ++ o.fees
            ),
            seen + t.id
          )
      }
    }
    end.copy(accepted = end.accepted.reverse, rejected = end.rejected.reverse, fees = end.fees.reverse)
  }
}
