package txn.core

import java.time.LocalDate

sealed trait Kind
object Kind {
  case object Deposit    extends Kind
  case object Withdrawal extends Kind
  case object Payment    extends Kind
  val all: List[Kind] = List(Deposit, Withdrawal, Payment)
}

sealed trait Segment
object Segment {
  case object Standard extends Segment
  case object Student  extends Segment
  case object Premium  extends Segment
}

final case class Transaction(
    id: String,
    date: LocalDate,
    account: String,
    kind: Kind,
    category: String,
    amount: BigDecimal
) {
  def signed: BigDecimal = if (kind == Kind.Deposit) amount else -amount
}

final case class Account(number: String, owner: String, segment: Segment, opening: BigDecimal)

/** Business settings, passed in from configuration. core never reads files itself. */
final case class RuleSettings(
    maxSinglePayment: BigDecimal,
    blockedCategories: Set[String],
    overdraftLimits: Map[Segment, BigDecimal],
    overdraftFee: BigDecimal,
    maxCashWithdrawal: BigDecimal = BigDecimal(300) // Guided 1
)
