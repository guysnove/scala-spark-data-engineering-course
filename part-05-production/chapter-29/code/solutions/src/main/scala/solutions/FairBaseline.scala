package solutions

import obs.{Check, Checks, DayProfile, Slo}

/** Exercise B: compare like with like. A daily load always starts a fresh cluster (a "cold" run); days 2 and 3 of the
  * three-day job ran on a cluster that was already warm. The run id says which kind a run was: "<job run>-load" for the
  * daily job, "<job run>-day_N" for the three-day job. Judge a run only against earlier runs of the same kind. */
object FairBaseline {
  def kind(runId: String): String = if (runId.endsWith("-load")) "daily" else "multi-day"
  def duration(p: DayProfile, runId: String, history: Seq[(DayProfile, String)], slo: Slo = Slo()): Check = {
    val same = history.filter { case (_, r) => kind(r) == kind(runId) }.map(_._1)
    val c = Checks.duration(p, same, slo)
    c.copy(detail = s"${c.detail} (baseline: ${same.size} earlier ${kind(runId)} runs)")
  }
}
