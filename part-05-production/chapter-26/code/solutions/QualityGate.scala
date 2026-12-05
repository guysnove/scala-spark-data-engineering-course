package cloud

/** Exercise A (solution): a quality gate. The job fails when too large a share of a day's rows is quarantined, because a
  * green run that rejects a third of the data (our run 1) is worse than a red one. Pure function, so it is unit-tested
  * locally; in CloudPipeline it is called right after the reconciliation:
  *   QualityGate.check(r.read, r.quarantined, a.get("max_quarantine_share").map(_.toDouble).getOrElse(0.02))
  */
object QualityGate {
  final case class Verdict(ok: Boolean, share: Double, message: String)
  def check(read: Long, quarantined: Long, maxShare: Double): Verdict = {
    require(read >= 0 && quarantined >= 0 && quarantined <= read, s"impossible counts: $quarantined of $read")
    require(maxShare >= 0 && maxShare <= 1, s"maxShare must be between 0 and 1: $maxShare")
    val share = if (read == 0) 0.0 else quarantined.toDouble / read
    if (share <= maxShare) Verdict(ok = true, share, f"quarantined ${share * 100}%.2f%% <= ${maxShare * 100}%.2f%%")
    else Verdict(ok = false, share, f"quarantined ${share * 100}%.2f%% > ${maxShare * 100}%.2f%%: stop and look before loading")
  }
}
