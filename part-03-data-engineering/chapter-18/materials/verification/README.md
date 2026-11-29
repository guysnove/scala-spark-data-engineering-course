# Chapter 18 — Verification record (29 November 2026)

## Environment
- Linux, 2 cores (shared with video rendering)
- OpenJDK 21.0.12, sbt 1.13.1, Scala 2.13.18
- Spark 4.2.1 local[2]; Delta Lake 4.4.1; spark-hive (a local Derby metastore)
- VS Code (code-server) 1.117 with Metals

## Performed
Every program was run for real, from a clean warehouse:
- `MakeSource`, `SnapshotDiff`, `sbt test` (4 of 4 passed);
- `ClaimsCdc process` for 1–5 Nov, with batch 3 crashed (`--crash`), re-run, and run again;
- `history CL0000095`, `Verify`, `Maintenance`;
- the four solutions.

## Not performed (documented only)
- Log-based CDC tools (Debezium, Kafka) and database triggers: described only. The feed is a file with the shape of a log-based feed.
- `RESTORE`: described, not run. Time travel (`VERSION AS OF`) was run.

Azure stays documented-only until a spending limit is agreed.

## Findings recorded honestly
- **Commit times wrap round within a day.** The generator's commit times wrap within a day (for example, lsn 4885 at 23:40 and lsn 12865 at 10:14 on 1 Nov). Each claim changes at most once a day, so per-claim order, SCD 2 validity across days and end-of-day states are unaffected. The video points it out and relies on lsn order.
- **The "before" history of CL0000095 is a diagram.** `history CL0000095` after batch 3 failed: the command selected `denial_reason`, which did not exist until 4 Nov. The command was fixed to select only existing columns. Because the run continued, the "before" state is shown as a labelled diagram using the run's lsn values. The "after" state is real output.
- **The tables never fragmented.** Our tables are small, so each MERGE rewrote the whole table: 1 and 2 files. OPTIMIZE went from 2 files to 1. VACUUM (0 hours, demo only) deleted 11 files. The video says the many-small-files problem appears at scale and was not reproduced here.
- **The first solutions run failed to compile.** It was fixed (`OrderMatters`) and re-run. `OrderMatters` initially compared the 1 and 2 Nov files and found 0 differences. It was changed to use the 3 and 4 Nov files, which include the late events: 1,615 differences.
- **Display filtering.** sbt `[info]` lines, Spark/Hive WARN/ERROR log lines, stack traces, and single-word `name)` lines left over from Spark warnings were removed from the displays. Program output is otherwise unchanged.

## Data and sources
- All data is synthetic.
- Case study: the FCA and PRA press releases. The video quotes the regulators, including that the data itself migrated successfully.
