package txn.core

/** Business rules. Each rule is a small pure function: (transaction, balance, account) -> Either. */
object Rules {
  type Rule = (Transaction, BigDecimal, Account) => Either[Violation, Unit]

  def singlePaymentLimit(s: RuleSettings): Rule = (t, _, _) =>
    Either.cond(
      t.kind != Kind.Payment || t.amount <= s.maxSinglePayment,
      (),
      Violation.OverLimit(t.amount, s.maxSinglePayment)
    )

  def blockedCategories(s: RuleSettings): Rule = (t, _, _) =>
    Either.cond(!s.blockedCategories.contains(t.category), (), Violation.BlockedCategory(t.category))

  def overdraft(s: RuleSettings): Rule = (t, balance, account) => {
    val limit = s.overdraftLimits.getOrElse(account.segment, BigDecimal(0))
    val after = balance + t.signed
    Either.cond(t.kind == Kind.Deposit || after >= -limit, (), Violation.Overdraft(after, limit))
  }

  def cashLimit(s: RuleSettings): Rule = (t, _, _) => // Guided 1
    Either.cond(
      t.kind != Kind.Withdrawal || t.amount <= s.maxCashWithdrawal,
      (),
      Violation.CashLimit(t.amount, s.maxCashWithdrawal)
    )

  def all(s: RuleSettings): List[Rule] = List(singlePaymentLimit(s), cashLimit(s), blockedCategories(s), overdraft(s))

  /** Run the rules in order; the first violation wins. */
  def check(rules: List[Rule], t: Transaction, balance: BigDecimal, account: Account): Either[Violation, Unit] =
    rules.foldLeft[Either[Violation, Unit]](Right(()))((acc, rule) => acc.flatMap(_ => rule(t, balance, account)))
}
