package txn.core

import java.time.LocalDate

/** Problems with the FORMAT of a line: the data could not be understood. */
sealed trait ParseError { def line: Int; def message: String }
object ParseError {
  final case class WrongFieldCount(line: Int, found: Int) extends ParseError {
    def message = s"expected 6 fields, found $found"
  }
  final case class MissingField(line: Int, field: String) extends ParseError { def message = s"missing $field"        }
  final case class BadDate(line: Int, text: String)       extends ParseError { def message = s"'$text' is not a date" }
  final case class BadAmount(line: Int, text: String) extends ParseError {
    def message = s"'$text' is not a positive amount"
  }
  final case class UnknownKind(line: Int, text: String) extends ParseError { def message = s"unknown type '$text'" }
}

/** Problems with the MEANING of a valid transaction: a business rule said no. */
sealed trait Violation { def message: String }
object Violation {
  final case class UnknownAccount(account: String) extends Violation { def message = s"unknown account $account" }
  final case class DuplicateId(id: String)         extends Violation { def message = s"duplicate id $id"         }
  final case class OverLimit(amount: BigDecimal, limit: BigDecimal) extends Violation {
    def message = s"payment $amount above the single-payment limit $limit"
  }
  final case class BlockedCategory(category: String) extends Violation {
    def message = s"category $category is blocked"
  }
  final case class Overdraft(balanceAfter: BigDecimal, limit: BigDecimal) extends Violation {
    def message = s"would leave $balanceAfter, beyond the overdraft limit of $limit"
  }
  final case class OutOfPeriod(date: LocalDate, month: String) extends Violation {
    def message = s"$date is outside $month"
  }
  final case class CashLimit(amount: BigDecimal, limit: BigDecimal) extends Violation { // Guided 1
    def message = s"cash withdrawal $amount above the limit $limit"
  }
}
