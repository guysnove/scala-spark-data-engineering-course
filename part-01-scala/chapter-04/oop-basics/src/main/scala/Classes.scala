// Classes and objects: a blueprint, and the things built from it.
class BankAccount(val owner: String, val number: String, openingBalance: BigDecimal) {
  private var balance: BigDecimal = openingBalance          // private: only this class can change it

  def currentBalance: BigDecimal = balance                  // read-only view of the balance

  def deposit(amount: BigDecimal): Unit = {
    require(amount > 0, s"deposit must be positive, got $amount")
    balance += amount
  }

  def withdraw(amount: BigDecimal): Boolean =
    if (amount <= 0 || amount > balance) false              // refuse; the balance never goes negative
    else { balance -= amount; true }

  override def toString: String = s"$number ($owner): £$balance"
}

object Classes {
  def main(args: Array[String]): Unit = {
    val a = new BankAccount("Amara Okafor", "NW-1001", BigDecimal("250.00"))   // an object (instance) of the class
    val b = new BankAccount("Ben Hughes", "NW-1002", BigDecimal("40.00"))
    a.deposit(BigDecimal("100.00"))
    println(a)
    println(b)
    println(s"Ben withdraws £60: ${b.withdraw(BigDecimal("60.00"))}")
    println(s"Ben withdraws £25: ${b.withdraw(BigDecimal("25.00"))}")
    println(b)
    println(s"Amara's owner field: ${a.owner}, balance: ${a.currentBalance}")
    try a.deposit(BigDecimal("-5")) catch { case e: IllegalArgumentException => println(s"Refused: ${e.getMessage}") }
  }
}
