// Inheritance and polymorphism: different kinds of account, used through one common type.
abstract class Account(val number: String, protected var balance: BigDecimal) {
  def kind: String                                          // abstract: every subclass must say what it is
  def canWithdraw(amount: BigDecimal): Boolean              // abstract: each kind has its own rule
  def withdraw(amount: BigDecimal): Boolean =
    if (amount > 0 && canWithdraw(amount)) { balance -= amount; true } else false
  def monthEnd(): Unit = ()                                 // concrete: does nothing unless overridden
  override def toString: String = f"$kind%-8s $number  £$balance%9s"
}

class CurrentAccount(number: String, opening: BigDecimal, overdraftLimit: BigDecimal) extends Account(number, opening) {
  def kind = "current"
  def canWithdraw(amount: BigDecimal): Boolean = balance - amount >= -overdraftLimit
}

class SavingsAccount(number: String, opening: BigDecimal, annualRate: BigDecimal) extends Account(number, opening) {
  def kind = "savings"
  def canWithdraw(amount: BigDecimal): Boolean = amount <= balance            // never overdrawn
  override def monthEnd(): Unit =                                             // adds interest
    balance = (balance + balance * annualRate / 12).setScale(2, BigDecimal.RoundingMode.HALF_UP)
}

object Inheritance {
  def main(args: Array[String]): Unit = {
    val accounts: List[Account] = List(
      new CurrentAccount("NW-2001", BigDecimal("100.00"), BigDecimal("200.00")),
      new SavingsAccount("NW-2002", BigDecimal("1200.00"), BigDecimal("0.04")))
    for (acc <- accounts) {                                  // the same code works for every kind: polymorphism
      val ok = acc.withdraw(BigDecimal("250.00"))
      acc.monthEnd()
      println(s"$acc   withdraw 250 accepted: $ok")
    }
    val s = new SavingsAccount("NW-2003", BigDecimal("100.00"), BigDecimal("0.04"))
    println(s"withdraw 250 from savings with £100: ${s.withdraw(BigDecimal("250.00"))}")
  }
}
