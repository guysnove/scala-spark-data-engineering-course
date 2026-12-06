# Chapter 29 Exercises

A daily run costs about $0.03 (3.7 minutes of one node). SQL queries wake the serverless warehouse, which stops after 1 idle minute.

## Guided (done with the video)
1. **Instrument the pipeline.** Read `cloud.Log`, `obs.StageMetrics`, and `keepMetrics` in `CloudPipeline.main`. Deploy, run, then:
   `SELECT split(phase,' - ')[0], count(*), sum(executor_run_ms) FROM claims_dev.ops.stage_metrics WHERE run_id = '<run>-day_3' GROUP BY 1`.
2. **SLOs as code.** Read `obs.Slo` and `obs.Checks`. Run `sbt "testOnly obs.*"` (15 tests). Change a threshold in a test and watch it fail.
3. **An incident.**
   1. Make the bad file: `sbt "runMain cloud.MakeData --days=5 --only=2026-11-04 --cents=2026-11-04 --out=data/incident"`.
   2. Upload it as `landing/claims/claims_2026-11-04.csv` and run `claims-daily-dev` with `day=2026-11-04`.
   3. Diagnose with the queries in `runbooks/data-quality-alert.md`.
   4. Recover: `DESCRIBE HISTORY`, `RESTORE`, reload.
   5. Verify, then write a report in the format of `recorded/incident1/incident-report.md`.
4. **A late file.** Run `claims-daily-dev` with `day=2026-11-05` before the file exists. Read every attempt's times. Upload the file, then repair the run **with** `job_parameters`. Verify the day in `ops.health`.

## Independent
- **A · A plausibility rule.** Quarantine any claim line above $100,000 with the issue `amount above maximum`. Test it on a cents row, a normal row, and the real incident file.
- **B · A fair baseline.** Judge a run's duration only against earlier runs of the same kind: daily (`…-load`) or 3-day (`…-day_N`). Use the real numbers from `recorded/perf/2_run_log.txt`.
- **C · No default day.** A run without a valid `--day` (missing, empty, or impossible like `2026-13-01`) must fail before Spark starts. Then set the job parameter's default to `""`.
