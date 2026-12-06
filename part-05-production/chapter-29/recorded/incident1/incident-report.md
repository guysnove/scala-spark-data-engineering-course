# Incident report: claim amounts received in cents (dev, 6 December 2026)

*A simulated incident, run for real in the course's dev environment (`claims_dev`). The faulty file was made on purpose
by `MakeData --cents=2026-11-04`. Every time and number below comes from the Jobs API, `ops.health`, `ops.run_log`
or Delta history (files in this folder). Blame-free: it asks what let the error through, not who made it.*

## Summary

The claims file for 2026-11-04 arrived with amounts in cents and no decimal point (`143830` for $1,438.30). Every value
still parsed as a number, so the load task **succeeded**. The new monitor task failed the run 21 seconds later
(`mean_amount`: $124,871.10 against a usual $1,250.13). Re-running with a corrected file looked fixed but wasn't, and
that exposed a blind spot in the monitor. Version 1.4.1 added a check for it, and silver was restored with Delta time travel.

| | |
|---|---|
| Severity | CRITICAL (wrong amounts in silver and gold) |
| Detected by | the `monitor` task, automatically, 21 s after the load finished |
| Time to detect | 0 min 21 s after the bad data landed in silver |
| Time to recover | 24 min (15:56 failure → 16:20 verified) |
| Data affected | silver: 222,567 claims inserted and 58,961 existing claims overwritten with cents. Gold: paid amounts inflated, e.g. November $716,941,731.68 instead of $13,374,290.51 |

## Timeline (UTC)

| Time | Event |
|---|---|
| 15:52:55 | The 2026-11-04 file lands in `landing/claims/` (amounts in cents) |
| 15:53:01 | Daily run 1107381370796967 starts |
| 15:56:21 | `load` **succeeds**: 300,000 rows read, 1.0% quarantined (normal). Silver MERGE: 222,567 inserted, 58,961 updated |
| 15:56:42 | `monitor` **fails** the run: `mean_amount` CRITICAL, +9,888.7% vs the 3 earlier days |
| 15:58 | Diagnosis: day 4 has 1,139 amounts with a decimal point, against ~299,500 on other days; the raw text shows `143830` |
| 15:58:17 | Corrected file received; day 4 re-run (770312230114144) |
| 16:03:30 | Re-run: **every check OK**. But silver still holds 281,528 claims at a mean of $124,885.57 |
| 16:05:09 | Monitor 1.4.1 deployed, with a new check `silver_vs_bronze`; it runs on the unchanged data |
| 16:13:36 | `silver_vs_bronze` CRITICAL: $124,885.57 in silver vs $1,251.16 in the file |
| 16:14:13 | Silver restored to version 55 (before the bad load) by the table owner |
| 16:14:15 | Day 4 loaded again from the corrected file (352121466386566) |
| 16:20:40 | All 7 checks OK; silver agrees with the file ($1,251.33 vs $1,251.16); gold back to normal. **Closed** |

## Root cause (five whys)

1. **Why were amounts wrong?** The file's amounts were in cents.
2. **Why did the load accept them?** The only amount rules are "readable" and "not negative": 143830 is both.
3. **Why did the re-run not fix silver?** The MERGE updates a claim only when the incoming row has a higher version or a
   later update time. The corrected rows had the same version and time as the bad ones, so the bad rows stayed.
   (The rule is right for normal re-sends, and wrong for corrections.)
4. **Why did the monitor say "OK" after the re-run?** Its checks read the day's *file* (bronze), which was now correct.
   Nothing compared silver with the file.
5. **Why was there no contract on the amount's format?** The interface with the sender is a CSV header. The format of
   each value isn't agreed or checked.

## What went well

- The monitor ran even though the load succeeded (`run_if: ALL_DONE`), and failed the run within seconds.
- Every write is idempotent, and silver's history made an exact restore possible.
- The run log, `ops.health`, the stage metrics and Delta history answered every diagnosis question with a query.

## Actions

| Action | Status |
|---|---|
| Check that silver agrees with the file (`silver_vs_bronze`) | **Done** in 1.4.1, with unit tests |
| Runbook: a corrected file needs restore-then-reload, not just a re-run (`runbooks/data-quality-alert.md`) | **Done** |
| A plausibility rule: quarantine amounts above an agreed maximum (e.g. $100,000 per claim line) | Open (an exercise in this chapter) |
| Agree the file format with the sender, including the amount's format, and test it on arrival | Open |
| Let a correction replace rows with the same version (e.g. a `correction` flag on the file) | Open |
