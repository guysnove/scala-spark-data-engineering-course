# Chapter 30 Exercises

Costs: a daily run is about $0.04, and full reprocessing about $0.04. The subscription runs one cluster at a time, so never start a run while CI is deploying.

## Guided (done with the video)
1. **Sources and ingestion.** Read `platform.Sources` and `platform.FileTracker`. Run `sbt "testOnly platform.FileTrackerSpec"`. Make the day-6 files (`MakeData --gzip`, `MakePortal`), upload them to `landing/claims/` and `landing/portal/`, then run `claims-daily-dev` with `day=2026-11-06`. Read `ops.file_log`.
2. **History and gold.** Run `ops/seed_enrollment.sh initial`, then `changed`. After day 7, query `silver.member_plans` for a member who moved, and `gold.paid_by_plan_month`.
3. **The ten tests.** Repeat scenarios 1–8. Verify each one with the query in `recorded/scenarios/`, not with the run's color.
4. **Measure, then release.** Run `sbt 'set Test / javaOptions += "-Xmx6g"' "Test/runMain platform.Perf --files=…"`. Then release a version to production (GitHub release `vX.Y.Z`, then approve).

## Independent
- **A · A third sender.** A TPA sends pipe-delimited files `tpa_<day>.psv`. Add the source and a test; the header check must use the source's delimiter.
- **B · A late-arrival alert.** A WARNING when more than 30% of a day's rows had care more than 60 days before arrival. Test it with day 6's real numbers.
- **C · Which plan, on which day?** A function that returns a member's plan on a date, from `silver.member_plans`. Test it with M00032 on 1 and 8 November.
