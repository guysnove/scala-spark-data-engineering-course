# Incident report: the day-5 file was late (dev, 6 December 2026)

*Simulated and run for real in dev: the run for 2026-11-05 was started before its file was uploaded. Times and values
come from the Jobs API (`11_run_final.json`), `ops.health` and the driver logs in this folder. Blame-free.*

## Summary

The daily run for 2026-11-05 started before the file arrived. The load failed, the retry failed too, and the monitor
raised `freshness` CRITICAL, as designed. When the file arrived, the run was repaired. **The repair reported SUCCESS,
but it had loaded day 4 again**: without `job_parameters` in the repair request, the tasks ran with the job's default
day (`2026-11-04`). Nothing was harmed, because loading a day twice gives the same result. A second repair, passing
the day, loaded day 5. All checks are OK.

| | |
|---|---|
| Severity | CRITICAL (stale data: day 5 missing) |
| Detected by | the load failing, then `freshness` CRITICAL from the monitor (8 min 19 s after the scheduled start, mostly cluster start-up) |
| Time to recover | 20 min 32 s from the scheduled start (16:21:29 → 16:42:01) |
| Data affected | none wrong; day 5 late by 20 minutes |

## Timeline (UTC)

| Time | Event |
|---|---|
| 16:21:29 | Daily run 748253190604290 starts for 2026-11-05. The file isn't in landing |
| 16:29:07 | `load` attempt 0 fails after 411 s of cluster start-up: `no input files for 2026-11-05` |
| 16:29:08 | `load` attempt 1 (the retry) starts **1 second later**, and fails |
| 16:29:48 | `monitor` fails the run: `freshness` CRITICAL, latest day loaded 2026-11-04 |
| 16:32:31 | The file arrives |
| 16:32:32 | Repair 1 (`--rerun-all-failed-tasks`) |
| 16:36:17 | Repair 1: **SUCCESS**, but its driver log says `"day":"2026-11-04"`, and `ops.health` has no OK row for day 5 |
| 16:38:02 | Repair 2, with `job_parameters: {day: 2026-11-05}` |
| 16:42:01 | Day 5 loaded (300,000 rows, 1.0% quarantined); every check OK. **Closed** |

## What we learned

1. **Retries are for blips, not for missing data.** A retry can't load a file that isn't there. Detection (the failed
   load, then `freshness`) is what helped.
2. **The retry interval counts from the start of the failed attempt.** `min_retry_interval_millis: 120000` gave no wait
   at all, because the first attempt spent 411 s waiting for its cluster. This matches Databricks' documentation, and
   the comment in our `databricks.yml` was wrong.
3. **A green run isn't proof.** Repair 1 succeeded on the wrong day. What showed it: the structured log's `day` field,
   the run log, and `ops.health` rows per day.
4. **Idempotency turned a mistake into a non-event.** Loading day 4 a third time changed nothing.

## Actions

| Action | Status |
|---|---|
| Runbooks: a repair passes `job_parameters`; verify the day, not the run | **Done** (`runbooks/pipeline-failed.md`, `stale-data.md`) |
| Correct the retry comment in `databricks.yml` | **Done** |
| Remove the `day` parameter's default value, so a run without a day fails at once | Open (an exercise) |
| Start the load when the file arrives (a file arrival trigger), not at a fixed time | Open (documented in the runbook) |
