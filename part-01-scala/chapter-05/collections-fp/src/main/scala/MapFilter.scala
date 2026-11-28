// map, filter, flatMap and foreach: describe WHAT to do with each element, not how to loop.
case class Tx(account: String, category: String, amount: BigDecimal)

object MapFilter {
  def main(args: Array[String]): Unit = {
    val txs = List(Tx("NW-1001", "RENT", BigDecimal("1240.00")), Tx("NW-2001", "TRAVEL", BigDecimal("420.00")),
                   Tx("NW-1001", "GROCERIES", BigDecimal("72.40")), Tx("NW-3001", "TRAVEL", BigDecimal("2400.00")),
                   Tx("NW-2001", "GROCERIES", BigDecimal("30.00")))

    val amounts = txs.map(t => t.amount)                       // List[Tx] => List[BigDecimal]
    println(s"map:     $amounts")
    val withVat = amounts.map(_ * BigDecimal("1.2"))
    println(s"map:     $withVat")
    val travel = txs.filter(t => t.category == "TRAVEL")       // keep the ones where the test is true
    println(s"filter:  ${travel.map(_.account)}")
    val small = txs.filterNot(_.amount > 100)
    println(s"filterNot: ${small.map(_.amount)}")

    val lines = List("NW-1001,NW-1002", "NW-2001", "NW-3001,NW-3002,NW-3003")
    println(s"map:     ${lines.map(_.split(",").toList)}")       // a list of lists
    println(s"flatMap: ${lines.flatMap(_.split(",").toList)}")   // one flat list
    println(s"flatMap with Option: ${List("12.50", "abc", "7").flatMap(_.toDoubleOption)}")

    print("foreach: "); txs.foreach(t => print(s"${t.category} ")); println()   // only for side effects
    val chain = txs.filter(_.category == "GROCERIES").map(_.amount).sum
    println(s"chained: groceries total £$chain")
  }
}
