// Chapter 3 SOLUTIONS (guided 4, independent A and C) built on the project: apply configurable validation and transaction rules to an account's transactions.
// The rules are invented for this course and read from rules.conf.
import scala.io.Source
import scala.math.BigDecimal.RoundingMode

object BankCalculator {

  // ---------- 1. Reading the configuration (key = value lines; # starts a comment)
  def readLines(path: String): List[String] = {
    val source = Source.fromFile(path, "UTF-8")
    try source.getLines().toList finally source.close()
  }

  var rulesFile = "rules.conf"     // INDEPENDENT C: remember which file the rules came from, for error messages

  def setting(lines: List[String], key: String): String = {
    var found = ""
    for (line <- lines) {
      val clean = line.trim
      if (!clean.startsWith("#") && clean.contains("=")) {
        val parts = clean.split("=", 2)
        if (parts(0).trim == key) found = parts(1).trim
      }
    }
    if (found.isEmpty) throw new IllegalArgumentException(s"$rulesFile has no setting '$key'")
    found
  }

  def money(lines: List[String], key: String): BigDecimal = BigDecimal(setting(lines, key))

  // ---------- 2. Small, testable rules
  def isNumber(text: String): Boolean = text.trim.toDoubleOption.isDefined   // true for "72.40", false for "abc"

  def isBlocked(category: String, blockedList: String): Boolean = {
    var blocked = false
    for (c <- blockedList.split(",")) if (c.trim == category) blocked = true
    blocked
  }

  /** Returns "OK", or the reason the transaction must be rejected. */
  def validate(kind: String, amountText: String, category: String, balance: BigDecimal, withdrawnToday: BigDecimal,
               overdraftLimit: BigDecimal, maxSingle: BigDecimal, dailyLimit: BigDecimal, blocked: String, maxPayment: BigDecimal): String =
    if (!isNumber(amountText)) "amount is not a number"
    else if (BigDecimal(amountText.trim) <= 0) "amount must be positive"
    else kind match {
      case "DEPOSIT" => "OK"
      case "WITHDRAWAL" | "PAYMENT" =>
        val amount = BigDecimal(amountText.trim)
        if (isBlocked(category, blocked)) s"category $category is blocked"
        else if (kind == "PAYMENT" && amount > maxPayment) s"payment above ${maxPayment.setScale(2)}"     // GUIDED 4
        else if (kind == "WITHDRAWAL" && amount > maxSingle) s"single withdrawal above ${maxSingle.setScale(2)}"
        else if (kind == "WITHDRAWAL" && withdrawnToday + amount > dailyLimit) s"over the daily withdrawal limit (${dailyLimit.setScale(2)})"
        else if (balance - amount < -overdraftLimit) s"over the overdraft limit (${overdraftLimit.setScale(2)})"
        else "OK"
      case other => s"unknown transaction type $other"
    }

  def newBalance(kind: String, amount: BigDecimal, balance: BigDecimal): BigDecimal =
    if (kind == "DEPOSIT") balance + amount else balance - amount

  // INDEPENDENT C: print every rule; setting() already fails clearly if one is missing
  def printRules(lines: List[String], keys: List[String]): Unit = {
    println("Rules in force:")
    for (k <- keys) println(f"  $k%-24s ${setting(lines, k)}")
    println()
  }

  // ---------- 3. Processing every transaction, in order
  def main(args: Array[String]): Unit = {
    val rulesPath = if (args.length > 0) args(0) else "rules.conf"
    val dataPath  = if (args.length > 1) args(1) else "data/transactions.csv"
    rulesFile = rulesPath
    val rules = readLines(rulesPath)
    val overdraftLimit = money(rules, "overdraft.limit")
    val overdraftFee   = money(rules, "overdraft.fee")
    val maxSingle      = money(rules, "max.single.withdrawal")
    val dailyLimit     = money(rules, "daily.withdrawal.limit")
    val reviewAbove    = money(rules, "large.deposit.review")
    val blocked        = setting(rules, "blocked.categories")
    val maxPayment     = money(rules, "max.payment")                                              // GUIDED 4
    printRules(rules, List("opening.balance", "overdraft.limit", "overdraft.fee", "max.single.withdrawal", "daily.withdrawal.limit",
                           "blocked.categories", "large.deposit.review", "max.payment"))           // INDEPENDENT C

    var balance = money(rules, "opening.balance")
    var currentDay = ""
    var withdrawnToday = BigDecimal(0)
    var accepted = 0; var rejected = 0; var fees = BigDecimal(0)

    println(f"${"date"}%-11s ${"type"}%-10s ${"amount"}%9s  ${"result"}%-50s ${"balance"}%9s")
    println("-" * 96)
    for (line <- readLines(dataPath).drop(1)) {           // drop(1): skip the header line
      val f = line.split(",", -1)
      val (day, kind, category) = (f(0), f(1), f(3))
      if (day > currentDay) { currentDay = day; withdrawnToday = BigDecimal(0) }   // a new (later) day: reset the daily total

      val verdict =
        if (currentDay.nonEmpty && day < currentDay) "out of date order"                            // INDEPENDENT A: ISO dates compare as text
        else validate(kind, f(2), category, balance, withdrawnToday, overdraftLimit, maxSingle, dailyLimit, blocked, maxPayment)
      var note = ""
      if (verdict == "OK") {
        val amount = BigDecimal(f(2).trim)
        val wasInCredit = balance >= 0
        balance = newBalance(kind, amount, balance)
        if (kind == "WITHDRAWAL") withdrawnToday += amount
        if (wasInCredit && balance < 0) { balance -= overdraftFee; fees += overdraftFee; note = s" + fee ${overdraftFee.setScale(2)}" }
        if (kind == "DEPOSIT" && amount > reviewAbove) note += " (flagged for review)"
        accepted += 1
      } else rejected += 1

      val result = if (verdict == "OK") "accepted" + note else "REJECTED: " + verdict
      println(f"$day%-11s $kind%-10s ${f(2)}%9s  $result%-50s ${balance.setScale(2, RoundingMode.HALF_UP)}%9s")
    }
    println("-" * 96)
    println(s"accepted: $accepted   rejected: $rejected   fees charged: ${fees.setScale(2)}   closing balance: ${balance.setScale(2)}")
  }
}
