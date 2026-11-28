// Business rules as small, separate objects. Adding a rule = adding a class; the ledger doesn't change.
package bank

/** What a rule may look at: the transaction, the account, its customer, and the account's state right now. */
case class Context(tx: Transaction, account: Account, customer: Customer, balance: BigDecimal, withdrawnToday: BigDecimal)

trait Rule {
  def name: String
  def check(c: Context): Decision
}

case class PositiveAmount() extends Rule {
  val name = "positive amount"
  def check(c: Context): Decision = if (c.tx.amount > 0) Accepted else Rejected("amount must be positive")
}

case class BlockedCategories(blocked: List[String]) extends Rule {
  val name = "blocked categories"
  def check(c: Context): Decision = c.tx match {
    case Payment(_, _, _, category) if blocked.contains(category) => Rejected(s"category $category is blocked")
    case _                                                        => Accepted
  }
}

case class MaxSingleWithdrawal(limit: BigDecimal) extends Rule {
  val name = "max single withdrawal"
  def check(c: Context): Decision = c.tx match {
    case w: Withdrawal if w.amount > limit => Rejected(s"single withdrawal above $limit")
    case _                                 => Accepted
  }
}

case class DailyWithdrawalLimit(limit: BigDecimal) extends Rule {
  val name = "daily withdrawal limit"
  def check(c: Context): Decision = c.tx match {
    case w: Withdrawal if c.withdrawnToday + w.amount > limit => Rejected(s"over the daily withdrawal limit ($limit)")
    case _                                                    => Accepted
  }
}

/** Overdraft depends on the account and the customer: savings never; students less; premium more. */
case class OverdraftLimit(standard: BigDecimal, student: BigDecimal, premium: BigDecimal) extends Rule {
  val name = "overdraft limit"
  def limitFor(c: Context): BigDecimal = (c.account.kind, c.customer.segment) match {
    case (Savings, _)       => BigDecimal(0)
    case (Current, Student) => student
    case (Current, Premium) => premium
    case (Current, _)       => standard
  }
  def check(c: Context): Decision = c.tx match {
    case _: Deposit => Accepted
    case _: Refund  => Accepted                 // Independent B: the compiler did NOT find this one (the match has a catch-all case t)
    case t if c.balance - t.amount < -limitFor(c) => Rejected(s"over the overdraft limit (${limitFor(c)})")
    case _ => Accepted
  }
}

/** Guided 3: cash withdrawals above a limit are refused at the weekend. */
case class WeekendCashLimit(limit: BigDecimal, weekendDates: List[String]) extends Rule {
  val name = "weekend cash limit"
  def check(c: Context): Decision = c.tx match {
    case w: Withdrawal if weekendDates.contains(w.date) && w.amount > limit => Rejected(s"weekend cash limit ($limit)")
    case _                                                                => Accepted
  }
}
