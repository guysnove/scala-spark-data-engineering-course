package obs

/** Service level objectives for the claims pipeline, as code: reviewed, versioned and tested like everything else.
  * Each one is a promise to the people who use the data, with a number attached. */
final case class Slo(
  freshnessDays: Int = 0,               // the day's data is loaded by the time the monitor runs (0 days late)
  maxQuarantineWarn: Double = 0.02,     // normally ~1% of rows break a rule; above 2% someone should look
  maxQuarantineCrit: Double = 0.05,     // above 5%: something upstream changed; stop and page
  volumeTolerance: Double = 0.30,       // rows within ±30% of the recent median
  amountTolerance: Double = 0.25,       // mean claim amount within ±25% of the recent median
  durationFactor: Double = 1.5,         // a run slower than 1.5 × the recent median is a performance regression
  maxDurationMs: Long = 15 * 60 * 1000, // and no run of one day may take longer than 15 minutes
  silverTolerance: Double = 0.05        // 1.4.1: silver's amounts for the day's file within ±5% of the file's own (bronze)
)

/** One check's result: what was measured, against what, and whether it passed. */
final case class Check(name: String, severity: String, observed: String, threshold: String, ok: Boolean, detail: String) {
  def status: String = if (ok) "OK" else severity
}

/** What we know about one loaded day (from bronze, quarantine and the run log). */
final case class DayProfile(day: String, rows: Long, valid: Long, quarantined: Long, meanAmount: Double, totalMs: Long,
                            silverMean: Option[Double] = None)   // 1.4.1: mean amount of the silver claims whose latest version came from this day's file

/** The checks: pure functions of measurements, so each is unit-tested without Spark or a cluster. */
object Checks {
  val Critical = "CRITICAL"; val Warning = "WARNING"

  private def median(xs: Seq[Double]): Option[Double] =
    if (xs.isEmpty) None else { val s = xs.sorted; val n = s.size; Some(if (n % 2 == 1) s(n / 2) else (s(n / 2 - 1) + s(n / 2)) / 2) }
  private def pct(x: Double) = f"${x * 100}%.1f%%"

  def freshness(day: String, loaded: Seq[String]): Check = {
    val latest = loaded.maxOption.getOrElse("none")
    Check("freshness", Critical, s"latest day loaded: $latest", s"day $day loaded", loaded.contains(day),
      if (loaded.contains(day)) "data is current" else s"no successful load for $day: data is stale")
  }

  def reconciliation(p: DayProfile): Check =
    Check("reconciliation", Critical, s"${p.valid} valid + ${p.quarantined} quarantined", s"= ${p.rows} read",
      p.valid + p.quarantined == p.rows, "every row read is either loaded or quarantined")

  def quarantineRate(p: DayProfile, slo: Slo): Check = {
    val r = if (p.rows == 0) 1.0 else p.quarantined.toDouble / p.rows
    val sev = if (r > slo.maxQuarantineCrit) Critical else Warning
    Check("quarantine_rate", sev, pct(r), s"≤ ${pct(slo.maxQuarantineWarn)} (critical above ${pct(slo.maxQuarantineCrit)})",
      r <= slo.maxQuarantineWarn, s"${p.quarantined} of ${p.rows} rows broke a rule")
  }

  /** Compare today with the recent past. With no history yet, there is nothing to compare: pass, and say so. */
  private def drift(name: String, sev: String, today: Double, history: Seq[Double], tol: Double, fmt: Double => String): Check =
    median(history) match {
      case None => Check(name, sev, fmt(today), "no history yet", ok = true, "first day: baseline only")
      case Some(m) =>
        val change = if (m == 0) 0.0 else (today - m) / m
        Check(name, sev, fmt(today), s"${fmt(m)} ± ${pct(tol)}", math.abs(change) <= tol, f"${change * 100}%+.1f%% vs the median of ${history.size} earlier days")
    }

  def volume(p: DayProfile, history: Seq[DayProfile], slo: Slo): Check =
    drift("volume", Warning, p.rows.toDouble, history.map(_.rows.toDouble), slo.volumeTolerance, x => f"$x%,.0f rows")

  def amount(p: DayProfile, history: Seq[DayProfile], slo: Slo): Check =
    drift("mean_amount", Critical, p.meanAmount, history.map(_.meanAmount), slo.amountTolerance, x => f"$$$x%,.2f")

  def duration(p: DayProfile, history: Seq[DayProfile], slo: Slo): Check = {
    val m = median(history.map(_.totalMs.toDouble).filter(_ > 0))
    val limit = math.min(slo.maxDurationMs.toDouble, m.map(_ * slo.durationFactor).getOrElse(slo.maxDurationMs.toDouble))
    Check("duration", Warning, f"${p.totalMs / 1000.0}%.1f s", f"≤ ${limit / 1000}%.1f s", p.totalMs <= limit,
      m.fold("no history yet: the 15-minute SLO only")(x => f"recent median ${x / 1000}%.1f s × ${slo.durationFactor}"))
  }

  /** 1.4.1, after incident 1: the checks above judged only the file. A re-run with a corrected file passed them all,
    * while silver still held the wrong amounts. This one compares what silver holds with what the file says. */
  def silverAgrees(p: DayProfile, slo: Slo): Check = p.silverMean match {
    case None => Check("silver_vs_bronze", Critical, "no silver claims from this day's file", s"some, when ${p.valid} rows were valid",
      p.valid == 0, "the day's valid rows are not in silver")
    case Some(m) =>
      val change = if (p.meanAmount == 0) 0.0 else (m - p.meanAmount) / p.meanAmount
      Check("silver_vs_bronze", Critical, f"$$$m%,.2f in silver", f"$$${p.meanAmount}%,.2f (the file) ± ${pct(slo.silverTolerance)}",
        math.abs(change) <= slo.silverTolerance, f"${change * 100}%+.1f%% : silver claims whose latest version came from this day's file")
  }

  /** Every check for `day`. `history`: earlier days only (the comparison must not include the day being judged). */
  def all(day: String, profiles: Seq[DayProfile], slo: Slo = Slo()): Seq[Check] = {
    val fresh = freshness(day, profiles.map(_.day))
    profiles.find(_.day == day) match {
      case None => Seq(fresh)
      case Some(p) =>
        val history = profiles.filter(_.day < day).sortBy(_.day).takeRight(7)
        Seq(fresh, reconciliation(p), quarantineRate(p, slo), volume(p, history, slo), amount(p, history, slo), silverAgrees(p, slo),
          duration(p, history, slo))
    }
  }
}
