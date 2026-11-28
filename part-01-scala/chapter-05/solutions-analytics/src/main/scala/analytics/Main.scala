package analytics

import scala.io.Source

object Main {
  def readLines(path: String): List[String] = {
    val src = Source.fromFile(path, "UTF-8")
    try src.getLines().toList.drop(1) finally src.close()
  }

  def money(b: BigDecimal): String = f"£${b.setScale(2)}%,10.2f"

  def main(args: Array[String]): Unit = {
    val lines    = readLines("data/transactions.csv")
    val parsed   = lines.map(l => (l, Parse.transaction(l)))                    // keep the text for error reports
    val txs      = parsed.flatMap(_._2)                                         // only the valid ones
    val rejected = parsed.collect { case (l, None) => l }
    val accounts = readLines("data/accounts.csv").flatMap(Parse.account)

    println(s"Read ${lines.size} lines: ${txs.size} valid, ${rejected.size} rejected")
    rejected.foreach(l => println(s"  rejected: $l"))

    println("\nSpending by category")
    Report.totalsByCategory(txs).foreach { case (cat, total) => println(f"  $cat%-14s ${money(total)}") }

    println("\nMonth      money in     money out          net")
    Report.monthly(txs).foreach { case (m, in, out) => println(f"  $m ${money(in)} ${money(out)} ${money(in - out)}") }

    println("\nLargest 5 payments")
    Report.largest(txs, 5).foreach(t => println(f"  ${t.id} ${t.date} ${t.account} ${t.category}%-13s ${money(t.amount)}"))

    println("\nMost frequent merchants")
    Report.topMerchants(txs, 3).foreach { case (m, count, total) => println(f"  $m%-17s $count%2d payments ${money(total)}") }

    println("\nAccounts")
    accounts.foreach { a =>
      val mine = txs.filter(_.account == a.number)
      println(f"  ${a.number} ${a.owner}%-13s opening ${money(a.opening)}  closing ${money(Report.closing(a.opening, mine))}  (${mine.size} transactions)")
    }

    val ben = accounts.find(_.number == "NW-2001")
    ben.foreach { a =>
      println(s"\nRunning balance: ${a.number} ${a.owner}")
      Report.runningBalance(a.opening, txs.filter(_.account == a.number)).foreach { case (t, bal) =>
        println(f"  ${t.date} ${t.category}%-13s ${money(t.signed)} ${money(bal)}")
      }
    }

    println("\nAverage payment by category (Guided 3)")
    Extra.averageByCategory(txs).foreach { case (cat, avg) => println(f"  $cat%-14s ${money(avg)}") }

    println("\nOver budget (Independent A)")
    val budgets = Map("EATING_OUT" -> BigDecimal(300), "SUBSCRIPTIONS" -> BigDecimal(200), "GROCERIES" -> BigDecimal(200), "CASH" -> BigDecimal(150))
    Extra.budgetAlerts(txs, budgets).foreach { case (m, cat, over) => println(f"  $m $cat%-14s over by ${money(over)}") }

    println("\nMost common merchant words (Independent B)")
    Extra.merchantWords(txs, 5).foreach { case (w, c) => println(f"  $w%-12s $c") }
  }
}
