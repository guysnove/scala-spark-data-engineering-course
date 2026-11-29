# Chapter 17 — Verification record (29 November 2026)

## Environment
- Linux, 2 cores (shared with video rendering)
- OpenJDK 21.0.12, sbt 1.13.1, Scala 2.13.18
- Spark 4.2.1 local[2]; Delta Lake 4.4.1; spark-hive (a local Derby metastore)
- VS Code (code-server) 1.117 with Metals

## Performed
Every program was run for real, from a clean warehouse, in the order shown in the video:
- `MakeRaw`, `EtlVsElt`, `Pipeline plan`, `sbt test` (4 of 4 passed);
- the run sequence:
  - first run, re-run, `--force`;
  - backfill with an injected failure, then resume;
  - 6–7 Nov (late data);
  - report;
  - re-delivery of 4 Nov and reprocess;
  - report, status, lineage;
- `AuditTour` and the four solutions.

Step times (8–58 s) reflect a 2-core machine that was rendering video at the same time.

## Not performed (documented only)
- Streaming, Lambda and Kappa architectures: described only. Structured Streaming was used in Chapter 15.
- Production orchestrators (parallel levels, schedules, retries) and OpenLineage: described only.

Azure stays documented-only until a spending limit is agreed.

## Findings recorded honestly
- The CSV writer in `MakeRaw` dropped the planned leading and trailing spaces in store codes (`" s01 "` became `s01`). The comment and the mapping rule were corrected to say "lower case". The mapping still trims.
- In `AuditTour`, the first capture used `.show(2)` after ordering, so the late row did not appear. The query was fixed to show one late row and one P007 row, then re-run on the same (read-only) state.
- In `LateArrivals`, the first version failed with a GROUP BY error. It was fixed (group by `_batch_date, event_date`) and re-run.
- Guided 4 exposed a design gap: a new gold table gets no rows for dates whose latest silver run changed nothing. This is explained in the video and the workbook, with a rebuild extension.
- The ETL vs ELT timings mostly reflect start-up costs (the first table write initialises the catalog). The video says so and draws no performance conclusion.
- Display filtering: sbt `[info]` lines and Spark/Hive WARN/ERROR log lines were removed. Lines consisting of a single word followed by `)` were also removed; these were the tail ends of Spark warnings about partition and column names. Program output is otherwise unchanged. The `[error] nonzero exit code` line from the failed backfill is kept on purpose.

## Data and sources
- All data is synthetic.
- Case study: PHE's official statement is cited. The detail about the spreadsheet format comes from press reports and is labelled as such in the video.
