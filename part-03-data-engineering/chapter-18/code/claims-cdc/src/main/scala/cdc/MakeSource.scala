package cdc

import scala.util.Random
import scala.collection.mutable

/** A synthetic claims system (no real people or providers) and what it emits over five days:
  *   data/cdc/day=2026-11-0N/events.json   change events from the database log: op c/u/d, lsn, transaction, full row image
  *   data/snapshots/claims_2026-11-0N.csv  a full copy of the claims table at the end of each day
  * Planted on purpose, as real CDC feeds do: events out of order within a file, ~1% delivered twice, 200 events from
  * 2 Nov delivered late (in the 4 Nov file), a transaction split across two files (3 and 4 Nov), and from 4 Nov a new
  * column, denial_reason. Plain Scala, not Spark: the source is a single ordered log. */
object MakeSource {
  case class Claim(id: String, member: String, provider: String, status: String, amount: BigDecimal)
  case class Event(lsn: Long, txn: String, txnSize: Int, ts: String, op: String, c: Claim, reason: Option[String], day: Int)

  def main(args: Array[String]): Unit = {
    val rnd = new Random(18)
    val state = mutable.LinkedHashMap.empty[String, Claim]
    val events = mutable.ArrayBuffer.empty[Event]
    var lsn = 1000L; var txnNo = 0; var nextClaim = 1
    def money(x: Double) = BigDecimal(x).setScale(2, BigDecimal.RoundingMode.HALF_UP)
    for (day <- 1 to 5) {
      // the day's changes, as (op, claim) in the order the database commits them
      val changes = mutable.ArrayBuffer.empty[(String, Claim)]
      for (_ <- 1 to (if (day == 1) 20000 else 2000)) {
        val c = Claim(f"CL$nextClaim%07d", f"M${rnd.nextInt(5000) + 1}%05d", f"P${rnd.nextInt(300) + 1}%04d", "SUBMITTED", money(50 + rnd.nextInt(200000) / 100.0))
        nextClaim += 1; changes += (("c", c))
      }
      if (day > 1) {
        val live = state.values.toVector
        for (c <- rnd.shuffle(live).take(6000)) c.status match {
          case "SUBMITTED" => changes += (("u", c.copy(status = "ADJUDICATED", amount = if (rnd.nextInt(10) == 0) money((c.amount * 0.9).toDouble) else c.amount)))
          case "ADJUDICATED" => changes += (("u", c.copy(status = if (rnd.nextInt(5) == 0) "DENIED" else "PAID")))
          case _ => if (rnd.nextInt(20) == 0) changes += (("u", c.copy(amount = money((c.amount + 10).toDouble))))     // a late correction
        }
        for (c <- rnd.shuffle(live).take(150)) changes += (("d", c))                                                     // voided claims
      }
      // commit: group changes into transactions of 1–3 events, apply to state; one claim at most once per day (simple)
      val seen = mutable.Set.empty[String]
      val todo = changes.filter { case (_, c) => seen.add(c.id) }
      var i = 0; var minute = 8 * 60
      while (i < todo.size) {
        val size = math.min(1 + rnd.nextInt(3), todo.size - i); txnNo += 1; minute += 1 + (if (rnd.nextInt(4) == 0) 1 else 0)
        val ts = f"2026-11-0${day}T${(minute / 60) % 24}%02d:${minute % 60}%02d:00Z"
        for ((op, c) <- todo.slice(i, i + size)) {
          lsn += 1
          val reason = if (day >= 4 && c.status == "DENIED") Some(Seq("NOT_COVERED", "DUPLICATE", "MISSING_INFO")(rnd.nextInt(3))) else None
          events += Event(lsn, f"tx$txnNo%06d", size, ts, op, c, reason, day)
          if (op == "d") state.remove(c.id) else state(c.id) = c
        }
        i += size
      }
      // the end-of-day snapshot: the table as it is now (deleted claims are simply gone)
      val snap = new java.io.File(s"data/snapshots/claims_2026-11-0$day.csv"); snap.getParentFile.mkdirs()
      val w = new java.io.PrintWriter(snap)
      w.println("claim_id,member_id,provider_id,status,amount")
      for (c <- state.values) w.println(s"${c.id},${c.member},${c.provider},${c.status},${c.amount}")
      w.close()
    }
    // delivery: which file each event lands in (most on their own day), duplicates, and shuffling within a file
    val delivered = events.map { e => e -> e.day }.toMap.to(mutable.Map)
    for (e <- rnd.shuffle(events.filter(_.day == 2).toVector).take(200)) delivered(e) = 4                               // late
    val lastTxn3 = events.filter(e => e.day == 3 && e.txnSize >= 2).last.txn
    for (e <- events.filter(_.txn == lastTxn3).drop(1)) delivered(e) = 4                                               // split transaction
    def json(e: Event) = {
      val r = e.reason.map(x => s""","denial_reason":"$x"""").getOrElse(if (e.day >= 4) ""","denial_reason":null""" else "")
      s"""{"lsn":${e.lsn},"txn_id":"${e.txn}","txn_size":${e.txnSize},"commit_ts":"${e.ts}","op":"${e.op}","claim_id":"${e.c.id}",""" +
        s""""member_id":"${e.c.member}","provider_id":"${e.c.provider}","status":"${e.c.status}","amount":${e.c.amount}$r}"""
    }
    for (day <- 1 to 5) {
      val mine = events.filter(e => delivered(e) == day)
      val withDups = mine ++ rnd.shuffle(mine.toVector).take(mine.size / 100)                                            // at-least-once delivery
      val f = new java.io.File(s"data/cdc/day=2026-11-0$day/events.json"); f.getParentFile.mkdirs()
      val w = new java.io.PrintWriter(f); rnd.shuffle(withDups.toVector).foreach(e => w.println(json(e))); w.close()
      println(f"day 2026-11-0$day: ${events.count(_.day == day)}%,6d changes committed; file has ${withDups.size}%,6d events " +
        f"(${withDups.size - mine.size} duplicates${if (day == 4) ", 200 late from 2 Nov, the rest of transaction " + lastTxn3 else ""}); snapshot ${scala.io.Source.fromFile(s"data/snapshots/claims_2026-11-0$day.csv").getLines().size - 1}%,d claims")
    }
    println(s"last lsn $lsn; split transaction $lastTxn3 (size ${events.count(_.txn == lastTxn3)}): 1 event in the 3 Nov file, the rest in the 4 Nov file")
  }
}
