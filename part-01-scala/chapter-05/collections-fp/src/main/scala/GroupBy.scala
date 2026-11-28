// groupBy: split a collection into groups by a key — the heart of every report.
case class Payment(account: String, category: String, amount: BigDecimal)

object GroupBy {
  def main(args: Array[String]): Unit = {
    val ps = List(Payment("NW-1001", "RENT", BigDecimal("1240.00")), Payment("NW-2001", "TRAVEL", BigDecimal("420.00")),
                  Payment("NW-1001", "GROCERIES", BigDecimal("72.40")), Payment("NW-3001", "TRAVEL", BigDecimal("2400.00")),
                  Payment("NW-2001", "GROCERIES", BigDecimal("30.00")), Payment("NW-1001", "GROCERIES", BigDecimal("55.10")))

    val byCategory: Map[String, List[Payment]] = ps.groupBy(_.category)
    for ((cat, group) <- byCategory.toList.sortBy(_._1)) println(f"$cat%-10s ${group.size} payments")

    val totals = byCategory.map { case (cat, group) => cat -> group.map(_.amount).sum }
    for ((cat, t) <- totals.toList.sortBy(-_._2)) println(f"$cat%-10s £$t%8s")

    val perAccount = ps.groupMapReduce(_.account)(_.amount)(_ + _)    // group, map each, reduce each group
    println(s"groupMapReduce per account: ${perAccount.toList.sorted}")
    val biggest = ps.maxBy(_.amount); val top2 = ps.sortBy(-_.amount).take(2)
    println(s"maxBy: ${biggest.category} ${biggest.amount}; top 2: ${top2.map(p => p.category -> p.amount)}")
    val (large, rest) = ps.partition(_.amount >= 400)
    println(s"partition: ${large.size} large, ${rest.size} others")
  }
}
