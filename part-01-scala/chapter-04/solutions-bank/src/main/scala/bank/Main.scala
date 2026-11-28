// Chapter 4 project: an extensible customer and transaction management system (invented bank, synthetic data).
package bank

import scala.io.Source

object Main {
  def lines(path: String): List[String] = {
    val src = Source.fromFile(path, "UTF-8")
    try src.getLines().toList.drop(1) finally src.close()      // drop(1): skip the header
  }

  def loadCustomers(path: String): List[Customer] = {
    var result = List[Customer]()
    for (l <- lines(path)) { val f = l.split(","); result = result :+ Customer(f(0), f(1), Segment.parse(f(2))) }
    result
  }

  def loadAccounts(path: String): List[Account] = {
    var result = List[Account]()
    for (l <- lines(path)) {
      val f = l.split(",")
      val kind = if (f(2) == "SAVINGS") Savings else Current
      result = result :+ Account(f(0), f(1), kind, BigDecimal(f(3)))
    }
    result
  }

  def parseTransaction(l: String): Transaction = {
    val f = l.split(",")
    val (date, acc, amount, detail) = (f(0), f(1), BigDecimal(f(3)), f(4))
    f(2) match {
      case "DEPOSIT"    => Deposit(date, acc, amount, detail)
      case "WITHDRAWAL" => Withdrawal(date, acc, amount, detail)
      case "PAYMENT"    => Payment(date, acc, amount, detail)
      case "TRANSFER"   => Transfer(date, acc, amount, detail)
      case "REFUND"     => Refund(date, acc, amount, detail)
      case other        => throw new IllegalArgumentException(s"unknown transaction type $other")
    }
  }

  def main(args: Array[String]): Unit = {
    // sbt "run"  ·  sbt "run weekend"  ·  sbt "run refund"
    val weekend = args.contains("weekend")
    val txFile = if (args.contains("refund")) "data/transactions-refund.csv" else "data/transactions.csv"
    val customers = loadCustomers("data/customers.csv")
    val accounts  = loadAccounts("data/accounts.csv")
    val rules: List[Rule] = List(
      PositiveAmount(),
      BlockedCategories(List("GAMBLING", "CRYPTO")),
      MaxSingleWithdrawal(BigDecimal("500.00")),
      DailyWithdrawalLimit(BigDecimal("600.00")),
      OverdraftLimit(standard = BigDecimal("200.00"), student = BigDecimal("100.00"), premium = BigDecimal("1000.00"))) ++
      (if (weekend) List(WeekendCashLimit(BigDecimal("50.00"), List("2026-11-07", "2026-11-08"))) else Nil)
    val ledger = new Ledger(accounts, customers, rules, overdraftFee = BigDecimal("15.00"))

    var names = ""
    for (r <- rules) names += (if (names.isEmpty) r.name else " · " + r.name)
    println(s"Rules: $names")
    println("-" * 100)
    for (l <- lines(txFile)) {
      val tx = parseTransaction(l)
      val (decision, fee) = ledger.process(tx)
      val result = decision match {
        case Accepted if fee > 0 => s"accepted + fee $fee"
        case Accepted            => "accepted"
        case Rejected(reason)    => s"REJECTED: $reason"
      }
      val kind = tx.getClass.getSimpleName
      println(f"${tx.date}  ${tx.account}%-8s $kind%-10s ${tx.amount}%9s  $result")
    }
    println("-" * 100)
    for (st <- ledger.allStates)
      println(f"${st.account.number}%-8s ${st.customer.name}%-13s ${st.customer.segment.toString}%-8s ${st.account.kind.toString}%-8s £${st.currentBalance}%9s")
  
    println("-" * 100)
    for (st <- ledger.allStates) printStatement(ledger.statement(st))
  }

  def printStatement(s: Statement): Unit = {
    println(s"Statement ${s.account.number} · ${s.customer.name}")
    println(f"  ${"opening"}%-42s ${""}%9s £${s.opening}%9s")
    for (l <- s.lines) println(f"  ${l.date} ${l.description}%-31s ${l.amount}%9s £${l.balance}%9s")
    println(f"  ${"closing"}%-42s ${""}%9s £${s.closing}%9s")
  }
}
