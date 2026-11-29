# Chapter 25 — Verification record (29 November 2026)

## Environment
- Linux, 2 cores (shared with video rendering); OpenJDK 21; sbt 1.13.1; Scala 2.13.18
- Spark 4.2.1 `local[2]`, Delta Lake 4.4.1, ScalaTest 3.2.19
- VS Code (code-server) 1.117 with Metals for code screenshots

## Performed (everything shown is real output)
`sbt Test/compile`; one suite (ValidateSpec, 6 tests); fast tests (33); slow tests (6); test reports; `bin/ci.sh` (33 + 6 tests, package); three deliberate code changes, each run against the relevant suites and then undone (BUG-17 reintroduced; APPROVED counted as paid; a fixture with an extra `currency` column); the suites re-run green afterwards; the pipeline by hand for day 1, day 2, day 2 again and a day with no files; the structured log; solutions A and B.

Hand check of the golden file: after day 2 silver holds C001 v2 (PAID 120.00, M01, Oct), C002 v2 (PAID 1,250.50, M02, Oct), C003 v2 (DENIED, M03, Oct), C010 (DENIED 0.00, M05, Oct), C011 (PAID 75.25, M05, Oct), C012 (PAID 210.00, M01, Nov), C013 (APPROVED, M02, Nov) — giving exactly the six rows of `golden/gold_after_day2.csv`. The golden file was written from the first run's output only after this hand check (that first run failed against an empty golden file, as intended).

## Not performed (documented only)
- `.github/workflows/ci.yml` was not run: CI/CD is Chapter 28.
- ScalaCheck is mentioned, not used; property tests use seeded `scala.util.Random`.
- No cloud resources. Azure stays documented-only until a subscription and spending limit are agreed (Chapter 26).
- Case study reported from PHE's statement (official: file-size limit) and press reports (the .xls row-limit mechanism, via The Register citing the BBC); the video separates the two.

## Findings recorded honestly
- **Lost CI reports.** The first `bin/ci.sh` ran fast then slow tests; the second `testOnly` rewrote every suite's XML report, including excluded suites, with `tests="0"` (shown in the video). The script now moves each stage's reports to `target/reports/fast` and `target/reports/slow`; the re-run shows 33 and 6 tests.
- **Slow integration tests.** First full run: about a minute per integration test (with video rendering on the same 2 cores). Setting `spark.databricks.delta.snapshotPartitions=2` in the test session roughly halved them; recorded slow run: 74 s for 6 tests. Remaining cost is recorded as TD-6 in the debt register.
- **The regression test misses BUG-17.** Reintroducing the bug changed C013's status but not gold (neither SUBMITTED nor APPROVED counts as paid), so the golden test passed; the unit and integration tests failed. Presented as a finding about golden tests.
- `MemoryStream` is an internal Spark API (`org.apache.spark.sql.execution.streaming.runtime`), used only in a test.
- The test JVM heap is 1 GB (`-Xmx1g` after the 2 GB run setting) because tests use tiny data.
- Output filtering: sbt's `[info]` prefixes and stack traces are removed; suite headers with no tests (all excluded by a tag) are hidden in the video.

## Data and sources
All data synthetic. Case study: PHE statement, 5 October 2020; The Register, 5 October 2020.
