package txn.app

import txn.core._

/** Independent C: the summary as JSON, built with ujson. */
object JsonReport {
  def summary(cfg: AppConfig, accounts: List[Account], o: Outcome): String = ujson.write(
    ujson.Obj(
      "period"   -> cfg.period.toString,
      "accepted" -> o.accepted.size,
      "rejected" -> o.rejected.size,
      "accounts" -> ujson.Arr(
        Summary.accounts(accounts, o).map(s => ujson.Obj("number" -> s.number, "closing" -> s.closing.toString)): _*
      ),
      "spending" -> ujson.Obj.from(Summary.spendingByCategory(o).map { case (c, t) => c -> ujson.Str(t.toString) })
    ),
    indent = 2
  )
}
