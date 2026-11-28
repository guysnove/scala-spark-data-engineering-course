// The domain model: customers, accounts, transactions — as immutable case classes and sealed traits.
package bank

sealed trait Segment
case object Standard extends Segment
case object Student  extends Segment
case object Premium  extends Segment

object Segment {
  def parse(text: String): Segment = text.trim.toUpperCase match {
    case "STANDARD" => Standard
    case "STUDENT"  => Student
    case "PREMIUM"  => Premium
    case other      => throw new IllegalArgumentException(s"unknown segment '$other'")
  }
}

case class Customer(id: String, name: String, segment: Segment)

sealed trait AccountKind
case object Current extends AccountKind
case object Savings extends AccountKind

case class Account(number: String, customerId: String, kind: AccountKind, opening: BigDecimal)

sealed trait Transaction {
  def date: String
  def account: String
  def amount: BigDecimal
}
case class Deposit(date: String, account: String, amount: BigDecimal, source: String) extends Transaction
case class Withdrawal(date: String, account: String, amount: BigDecimal, atm: String) extends Transaction
case class Payment(date: String, account: String, amount: BigDecimal, category: String) extends Transaction
case class Transfer(date: String, account: String, amount: BigDecimal, toAccount: String) extends Transaction

sealed trait Decision
case object Accepted extends Decision
case class Rejected(reason: String) extends Decision
