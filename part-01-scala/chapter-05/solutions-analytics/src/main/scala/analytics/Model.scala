// Chapter 5 project: process and summarise financial transactions with functional programming (synthetic data).
package analytics

import java.time.LocalDate

sealed trait Kind
case object Deposit    extends Kind
case object Payment    extends Kind
case object Withdrawal extends Kind

case class Transaction(id: String, date: LocalDate, account: String, kind: Kind, category: String, merchant: String, amount: BigDecimal) {
  def signed: BigDecimal = if (kind == Deposit) amount else -amount     // money in is +, money out is -
  def month: String = date.toString.take(7)                             // "2026-11"
}

case class AccountInfo(number: String, owner: String, opening: BigDecimal)
