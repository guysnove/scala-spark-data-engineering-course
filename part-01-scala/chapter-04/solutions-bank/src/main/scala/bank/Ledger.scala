// The ledger owns the changing state and hides it behind a small interface (encapsulation).
package bank

import scala.math.BigDecimal.RoundingMode

/** The changing state of ONE account. Only the ledger can change it. */
class AccountState(val account: Account, val customer: Customer) {
  private var balance: BigDecimal = account.opening
  private var withdrawalDay = ""
  private var withdrawnThatDay = BigDecimal(0)
  private var lines = List[StatementLine]()                 // Independent C

  def currentBalance: BigDecimal = balance
  def statementLines: List[StatementLine] = lines
  private[bank] def note(date: String, description: String, amount: BigDecimal): Unit = lines = lines :+ StatementLine(date, description, amount, balance)
  def withdrawnOn(date: String): BigDecimal = if (date == withdrawalDay) withdrawnThatDay else BigDecimal(0)

  private[bank] def add(amount: BigDecimal): Unit = balance = (balance + amount).setScale(2, RoundingMode.HALF_UP)
  private[bank] def recordWithdrawal(date: String, amount: BigDecimal): Unit = {
    if (date != withdrawalDay) { withdrawalDay = date; withdrawnThatDay = BigDecimal(0) }
    withdrawnThatDay += amount
  }
}

class Ledger(accounts: List[Account], customers: List[Customer], rules: List[Rule], overdraftFee: BigDecimal) {
  private val states: List[AccountState] = {
    var result = List[AccountState]()
    for (a <- accounts; c <- customers if c.id == a.customerId) result = result :+ new AccountState(a, c)
    result
  }

  def find(number: String): Option[AccountState] = {
    var found: Option[AccountState] = None
    for (s <- states) if (s.account.number == number) found = Some(s)
    found
  }

  def allStates: List[AccountState] = states

  def describe(tx: Transaction): String = tx match {
    case Deposit(_, _, _, source)    => s"deposit: $source"
    case Withdrawal(_, _, _, atm)    => s"cash: $atm"
    case Payment(_, _, _, category)  => s"payment: $category"
    case Transfer(_, _, _, to)       => s"transfer to $to"
    case Refund(_, _, _, original)   => s"refund of $original"
  }

  def statement(st: AccountState): Statement =
    Statement(st.account, st.customer, st.account.opening, st.statementLines, st.currentBalance)

  /** Apply one transaction: check every rule in order (the first rejection wins), then update the state. */
  def process(tx: Transaction): (Decision, BigDecimal) = find(tx.account) match {
    case None => (Rejected(s"unknown account ${tx.account}"), BigDecimal(0))
    case Some(st) =>
      val ctx = Context(tx, st.account, st.customer, st.currentBalance, st.withdrawnOn(tx.date))
      var decision: Decision = Accepted
      for (r <- rules) if (decision == Accepted) decision = r.check(ctx)
      decision match {
        case r: Rejected => (r, BigDecimal(0))
        case Accepted =>
          val before = st.currentBalance
          tx match {
            case d: Deposit    => st.add(d.amount)
            case w: Withdrawal => st.add(-w.amount); st.recordWithdrawal(w.date, w.amount)
            case p: Payment    => st.add(-p.amount)
            case r: Refund     => st.add(r.amount)          // Independent B: the compiler pointed here
            case t: Transfer   =>
              st.add(-t.amount)
              find(t.toAccount) match {
                case Some(target) => target.add(t.amount); target.note(t.date, s"transfer from ${t.account}", t.amount)
                case None         => ()                    // money leaves the bank: an external transfer
              }
          }
          st.note(tx.date, describe(tx), st.currentBalance - before)
          val fee = if (before >= 0 && st.currentBalance < 0) overdraftFee else BigDecimal(0)
          if (fee > 0) { st.add(-fee); st.note(tx.date, "overdraft fee", -fee) }
          (Accepted, fee)
      }
  }
}
