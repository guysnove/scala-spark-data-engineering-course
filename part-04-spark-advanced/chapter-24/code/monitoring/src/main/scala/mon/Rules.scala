package mon

import java.sql.Timestamp
import org.apache.spark.sql.streaming.{GroupState, GroupStateTimeout}

case class Tx(txn_id: String, account_id: String, amount: java.math.BigDecimal, event_time: Timestamp)
/** What we remember per account between micro-batches: recent event times (last 10 minutes), a running count and total. */
case class AcctState(recent: Seq[Long], n: Long, total: Double, lastBurstAlertMs: Long)
case class Alert(alert_id: String, account_id: String, rule: String, txn_id: String, event_time: Timestamp, detail: String)

/** Stateful rules per account, run by flatMapGroupsWithState. Alert ids are deterministic (rule + transaction), so writing
  * the same alert twice (after a retry or a recovery) can be recognised and ignored downstream. */
object Rules {
  val burstSize = 5; val burstWindowMs = 2000L; val spikeFactor = 10.0; val idleTimeoutMs = 30 * 60000L

  def apply(account: String, txns: Iterator[Tx], state: GroupState[AcctState]): Iterator[Alert] = {
    if (state.hasTimedOut) { state.remove(); return Iterator.empty }        // no events for 30 minutes of event time: forget
    var s = state.getOption.getOrElse(AcctState(Seq(), 0, 0, 0))
    val out = scala.collection.mutable.ArrayBuffer[Alert]()
    for (t <- txns.toSeq.sortBy(_.event_time.getTime)) {
      val ms = t.event_time.getTime; val amount = t.amount.doubleValue
      val latest = math.max(ms, s.recent.maxOption.getOrElse(ms))
      val recent = (s.recent :+ ms).filter(_ > latest - 10 * 60000L)               // keep 10 minutes: late events still find their neighbours
      val near = recent.count(x => x > ms - burstWindowMs && x <= ms)               // this one and those up to 2 s before it
      if (near >= burstSize && math.abs(ms - s.lastBurstAlertMs) > 60000L) {         // at most one burst alert a minute
        out += Alert(s"burst-${t.txn_id}", account, "burst", t.txn_id, t.event_time, s"$near transactions within 2 s")
        s = s.copy(lastBurstAlertMs = ms)
      }
      if (s.n >= 5 && amount > spikeFactor * (s.total / s.n))
        out += Alert(s"spike-${t.txn_id}", account, "spike", t.txn_id, t.event_time, f"amount $amount%.2f vs average ${s.total / s.n}%.2f")
      s = s.copy(recent = recent, n = s.n + 1, total = s.total + amount)
    }
    state.update(s)
    val latest = s.recent.maxOption.getOrElse(0L)
    state.setTimeoutTimestamp(math.max(latest, state.getCurrentWatermarkMs()) + idleTimeoutMs)
    out.iterator
  }
}

/** The "external" alerting system, simulated on local files (no real service is called). Delivery fails transiently
  * (about 1 attempt in 4), so the sender retries with exponential backoff; the receiver de-duplicates by alert_id,
  * the idempotency key, as a well-designed API would. */
object Notifier {
  private val dir = new java.io.File("logs/notifier"); dir.mkdirs()
  private val received = new java.io.File(dir, "received.jsonl")
  private def receivedIds(): Set[String] =
    if (!received.exists) Set() else scala.io.Source.fromFile(received).getLines().map(_.split("\"")(3)).toSet
  case class Stats(var attempts: Int = 0, var retries: Int = 0, var delivered: Int = 0, var duplicates: Int = 0)

  def deliver(alerts: Seq[Alert]): Stats = synchronized {
    val st = Stats(); var seen = receivedIds()
    val w = new java.io.FileWriter(received, true)
    for (a <- alerts) {
      var attempt = 0; var done = false
      while (!done) {
        attempt += 1; st.attempts += 1
        val transient = attempt < 4 && math.abs((a.alert_id + attempt).hashCode) % 4 == 0      // simulated network error
        if (transient) { st.retries += 1; Thread.sleep(50L << attempt) }                     // backoff: 100, 200, 400 ms
        else {
          if (seen(a.alert_id)) st.duplicates += 1                                           // already received: ignore
          else { w.write(s"""{"alert_id":"${a.alert_id}","rule":"${a.rule}","account_id":"${a.account_id}"}""" + "\n"); seen += a.alert_id; st.delivered += 1 }
          done = true
        }
      }
    }
    w.close(); st
  }
}
