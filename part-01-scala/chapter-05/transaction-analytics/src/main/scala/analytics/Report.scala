// The analysis: small pure functions, each built from map, filter, groupBy, fold...
package analytics

object Report {
  def spending(txs: List[Transaction]): List[Transaction] = txs.filter(_.kind != Deposit)

  def totalsByCategory(txs: List[Transaction]): List[(String, BigDecimal)] =
    spending(txs).groupMapReduce(_.category)(_.amount)(_ + _).toList.sortBy { case (_, total) => -total }

  def monthly(txs: List[Transaction]): List[(String, BigDecimal, BigDecimal)] =
    txs.groupBy(_.month).toList.sorted(Ordering.by[(String, List[Transaction]), String](_._1)).map { case (month, group) =>
      val in  = group.filter(_.kind == Deposit).map(_.amount).sum
      val out = spending(group).map(_.amount).sum
      (month, in, out)
    }

  def largest(txs: List[Transaction], n: Int): List[Transaction] = spending(txs).sortBy(-_.amount).take(n)

  def topMerchants(txs: List[Transaction], n: Int): List[(String, Int, BigDecimal)] =
    spending(txs).groupBy(_.merchant).toList
      .map { case (m, group) => (m, group.size, group.map(_.amount).sum) }
      .sortBy { case (_, count, total) => (-count, -total) }
      .take(n)

  /** Running balance of one account, one entry per transaction: (transaction, balance after it). */
  def runningBalance(opening: BigDecimal, txs: List[Transaction]): List[(Transaction, BigDecimal)] =
    txs.zip(txs.scanLeft(opening)(_ + _.signed).tail)

  def closing(opening: BigDecimal, txs: List[Transaction]): BigDecimal = txs.foldLeft(opening)(_ + _.signed)
}
