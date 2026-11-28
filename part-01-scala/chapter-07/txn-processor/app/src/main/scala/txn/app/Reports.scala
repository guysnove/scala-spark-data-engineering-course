package txn.app

import txn.core._

/** Turning results into text. Pure: lists of lines in, lists of lines out. */
object Reports {
  def money(b: BigDecimal): String = f"${b.setScale(2)}%,12.2f"

  def summary(
      cfg: AppConfig,
      read: Int,
      parseErrors: List[ParseError],
      accounts: List[Account],
      o: Outcome
  ): List[String] =
    List(
      s"Transaction summary for ${cfg.period}",
      s"lines read ${read}, format errors ${parseErrors.size}, accepted ${o.accepted.size}, rejected ${o.rejected.size}, fees ${o.fees.size}",
      "",
      f"${"account"}%-8s ${"owner"}%-13s ${"opening"}%12s ${"in"}%12s ${"out"}%12s ${"fees"}%12s ${"closing"}%12s"
    ) ++
      Summary
        .accounts(accounts, o)
        .map(s =>
          f"${s.number}%-8s ${s.owner}%-13s ${money(s.opening)} ${money(s.moneyIn)} ${money(s.moneyOut)} ${money(s.fees)} ${money(s.closing)}"
        ) ++
      List("", "Spending by category") ++ Summary.spendingByCategory(o).map { case (c, t) =>
        f"  $c%-14s ${money(t)}"
      } ++
      List("", "Rejections by reason") ++ Summary.rejectionsByReason(o).map { case (r, n) => f"  $r%-16s $n%3d" } ++
      List("", "Largest payments") ++ Summary
        .largestPayments(o, 3)
        .map(t => f"  ${t.id} ${t.date} ${t.account} ${t.category}%-12s ${money(t.amount)}")

  def quoted(s: String): String = "\"" + s.replace("\"", "\"\"") + "\"" // CSV: a reason may contain commas

  def errors(parseErrors: List[ParseError], o: Outcome): List[String] =
    "source,line_or_id,reason" :: (parseErrors.map(e => s"format,line ${e.line},${quoted(e.message)}") ++
      o.rejected.map(r => s"rule,${r.transaction.id},${quoted(r.violation.message)}"))

  def accepted(o: Outcome): List[String] =
    "id,date,account,type,category,amount" :: o.accepted.map(t =>
      s"${t.id},${t.date},${t.account},${t.kind.toString.toUpperCase},${t.category},${t.amount}"
    )
}
