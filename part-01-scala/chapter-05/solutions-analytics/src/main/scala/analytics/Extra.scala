// Solutions: Guided 3 (averages), Independent A (budget alerts), Independent B (merchant word count).
package analytics

object Extra {
  def averageByCategory(txs: List[Transaction]): List[(String, BigDecimal)] =
    Report.spending(txs).groupBy(_.category).toList
      .map { case (cat, group) => cat -> (group.map(_.amount).sum / group.size).setScale(2, BigDecimal.RoundingMode.HALF_UP) }
      .sortBy(_._1)

  def budgetAlerts(txs: List[Transaction], budgets: Map[String, BigDecimal]): List[(String, String, BigDecimal)] =
    Report.spending(txs).groupMapReduce(t => (t.month, t.category))(_.amount)(_ + _).toList
      .flatMap { case ((month, cat), spent) =>
        budgets.get(cat).filter(spent > _).map(limit => (month, cat, spent - limit))   // only categories with a budget, only when over
      }
      .sorted

  def merchantWords(txs: List[Transaction], n: Int): List[(String, Int)] =
    txs.flatMap(_.merchant.toLowerCase.split(" ")).groupMapReduce(identity)(_ => 1)(_ + _).toList
      .sortBy { case (w, c) => (-c, w) }.take(n)
}
