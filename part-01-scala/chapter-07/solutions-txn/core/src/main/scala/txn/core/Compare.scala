package txn.core

/** Independent A: this month's spending by category against the previous month's (pure). */
object Compare {
  final case class Change(category: String, previous: BigDecimal, current: BigDecimal) {
    def percent: Option[BigDecimal] =
      if (previous == 0) None
      else Some(((current - previous) / previous * 100).setScale(1, BigDecimal.RoundingMode.HALF_UP))
  }

  def byCategory(previous: Map[String, BigDecimal], current: Map[String, BigDecimal]): List[Change] =
    (previous.keySet ++ current.keySet).toList.sorted.map(c =>
      Change(c, previous.getOrElse(c, 0), current.getOrElse(c, 0))
    )

  /** Spending by category from the lines of a previous accepted.csv (id,date,account,type,category,amount). */
  def spendingFromAccepted(lines: List[String]): Map[String, BigDecimal] =
    lines
      .drop(1)
      .map(_.split(","))
      .collect { case Array(_, _, _, t, c, a) if t != "DEPOSIT" => c -> BigDecimal(a) }
      .groupMapReduce(_._1)(_._2)(_ + _)
}
