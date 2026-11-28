// Objects: one instance, created the first time it is used.
object BankConfig {
  println("  (BankConfig is being created now)")       // runs once, on first use
  val name = "Northwind Bank (invented)"
  val overdraftFee = BigDecimal("15.00")
  private var nextId = 1000
  def newAccountNumber(): String = { nextId += 1; s"NW-$nextId" }
}

object Objects {
  def main(args: Array[String]): Unit = {
    println("main starts")
    println(BankConfig.name)
    println(BankConfig.newAccountNumber())
    println(BankConfig.newAccountNumber())
    println(s"same object everywhere: ${BankConfig eq BankConfig}; fee ${BankConfig.overdraftFee}")
  }
}
