package txn.core

final case class AccountSummary(
    number: String,
    owner: String,
    opening: BigDecimal,
    moneyIn: BigDecimal,
    moneyOut: BigDecimal,
    fees: BigDecimal,
    closing: BigDecimal
)

/** Financial summaries calculated from an Outcome. Pure. */
object Summary {
  def accounts(accounts: List[Account], o: Outcome): List[AccountSummary] = accounts.map { a =>
    val mine = o.accepted.filter(_.account == a.number)
    AccountSummary(
      a.number,
      a.owner,
      a.opening,
      mine.filter(_.kind == Kind.Deposit).map(_.amount).sum,
      mine.filter(_.kind != Kind.Deposit).map(_.amount).sum,
      o.fees.filter(_.account == a.number).map(_.amount).sum,
      o.balances(a.number)
    )
  }

  def spendingByCategory(o: Outcome): List[(String, BigDecimal)] =
    o.accepted.filter(_.kind != Kind.Deposit).groupMapReduce(_.category)(_.amount)(_ + _).toList.sortBy { case (c, t) =>
      (-t, c)
    }

  def rejectionsByReason(o: Outcome): List[(String, Int)] =
    o.rejected.groupMapReduce(_.violation.getClass.getSimpleName)(_ => 1)(_ + _).toList.sortBy { case (r, n) =>
      (-n, r)
    }

  def largestPayments(o: Outcome, n: Int): List[Transaction] =
    o.accepted.filter(_.kind == Kind.Payment).sortBy(t => (-t.amount, t.id)).take(n)
}
