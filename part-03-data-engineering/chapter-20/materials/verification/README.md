# Chapter 20 — Verification record (29 November 2026)

## Environment
- **Machine:** Linux, 2 cores, shared with video rendering.
- **Toolchain:** OpenJDK 21; sbt 1.13.1; Scala 2.13.18.
- **Spark:** Spark 4.2.1 local[2] with Delta Lake 4.4.1 and spark-hive, using an embedded Derby metastore.
- **Source database:** H2, embedded file database at `data/source/insurer`.
- **Screenshots:** VS Code (code-server) 1.117.

## Performed (everything shown in the video is real output)
- **Secrets:** `scripts/make-local-secrets.sh` generated random demo credentials in `local.env`, which is git-ignored. Output is masked.
- **Build, sources and validation:**
  - `sbt compile`, then the synthetic sources.
  - Validation of the real spec passed.
  - Validation of `broken.json` found 10 problems and ran nothing. sbt reported runner exit 2.
- **Tests:** `sbt test` passed 5 of 5.
- **Daily runs:**
  - Day 1, then day 2 (incremental).
  - Day 3 with a wrong password: policies FAILED, its dependents SKIPPED, claim_events SUCCEEDED. sbt reported runner exit 1.
  - Recovery.
- **Operations:**
  - Reprocessing of payments from 2 Nov.
  - `status`, the structured logs and the generated catalog.
  - A run in the `test` environment.
  - `ShowTables`.
- **Solutions:**
  - Guided 4 (MaskPii).
  - Independent A (agents, configuration only).
  - Independent B (LogReport).
  - Independent C (QuarantineReport).
- **Logs:** `chapter_runs.log` and `solutions_run.log` hold the captured output.

## Not performed (documented only)
- **Comparable products** were described, not run or compared: managed declarative pipelines (Databricks), dbt.
- **A real secret store** (Key Vault, Vault and similar) was not used. Secrets came from environment variables. Azure stays documented-only until a subscription and spending limit are agreed (Chapter 26).
- **Promotion dev → test → prod through CI/CD** is described only. Only the `dev` and `test` environments were run locally (Chapter 28 covers CI/CD).

## Findings recorded honestly
- **A bug found by a unit test.** The first version of the `dedupe` module wrote `orderBy(expr("at DESC"))`. Spark parsed `at DESC` as the column `at` aliased `DESC`, so the order was ascending and dedupe kept the oldest event, not the latest. The test "dedupe keeps the latest" failed. The module now parses the direction itself. The video tells this story.
- **NullType in Delta.** The first rules implementation produced an untyped empty array for datasets with no warn rules, and Delta rejected the `_warnings` column (NullType). The arrays are now cast to `array<string>`.
- **Solutions build fixes:**
  - A `sed` edit of `code/solutions/build.sbt` accidentally changed the Scala version to 2.13.20. It was set back to 2.13.18.
  - The solutions run first sourced `local.env` from the wrong folder. It now sources the framework's `local.env`.
- **A test data copy.** The capture harness copies code into a fresh workspace, excluding `data/` folders. That excluded `code/solutions/data/agents/agents_2026-11-01.csv`, so it was copied in by hand before the Independent A run. The file is part of the repository.
- **Masked output not displayed.** Guided 4's run shows counts and reconciliation. The masked customer values themselves were not printed.
- **Duplicates in quarantine.** `dev_quarantine.payments` has 52 rows from 4 runs: 12 + 7 + 13 + 20. The reprocess re-read the 2 Nov and 3 Nov files, so their bad rows were quarantined a second time under a new run id. This is the cost recorded in ADR 0003.
- **Exit codes in the logs.** The harness recorded the code of its display filter. Where sbt reported a nonzero runner exit, the log header shows that instead.
- **Display filtering.** Spark, Hive and sbt log noise was filtered from the displayed output.

## Data and sources
- All data is synthetic. No real customers or policies.
- Case study: NASA Mars Climate Orbiter Mishap Investigation Board, Phase I Report (1999).
