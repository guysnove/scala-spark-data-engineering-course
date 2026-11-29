# Chapter 17 Workbook — Enterprise ETL/ELT and Data Pipeline Architecture

- **Video:** `Chapter_17_Enterprise_ETL_ELT_and_Data_Pipeline_Architecture.mp4`
- **Code:** `code/pipeline` (package `etl`, with the steps in `etl.steps`). The solutions are in `code/solutions` and run inside `../pipeline`.
- **Setup:** run `sbt "runMain etl.MakeRaw"`, then `sbt "runMain etl.Pipeline plan"`.
- **Versions:** Spark 4.2.1, Delta Lake 4.4.1 and spark-hive; Scala 2.13.18; Java 21; ScalaTest 3.2.
- **Data:** a synthetic pharmacy chain: 20 stores, 80 products, and 7 daily files of about 6,000 transactions. No real people, products or prices.

## Learning objectives
- ETL versus ELT; batch versus streaming (Lambda and Kappa are described only).
- The medallion architecture:
  - bronze: as delivered, plus audit columns;
  - silver: typed and clean, one row per transaction;
  - gold: curated.
- A source-to-target mapping that *is* the transformation (`conf/mappings/silver_dispensing.csv`).
- Modular steps (`Step`, `StepContext`, `StepResult`) and three idempotent write patterns:
  - full refresh;
  - `replaceWhere` partitions;
  - MERGE by key with a row hash.
- Configuration-driven orchestration (`conf/pipeline.json`): dependency levels (Kahn's algorithm), FAILED, BLOCKED and ALREADY DONE, and resume.
- Audit columns, step records (`ops.step_runs`) and lineage (`ops.lineage`, plus column lineage from the configuration and mapping).
- Backfills (`run a:b`), late-arriving data (recompute affected event dates) and reprocessing (`--force`).

## Commands
| Command | What it does |
|---|---|
| `Pipeline plan` | prints the steps by dependency level |
| `Pipeline run 2026-11-01` | runs one batch date; steps that already SUCCEEDED are skipped |
| `Pipeline run 2026-11-02:2026-11-05` | a backfill over a range of batch dates |
| `Pipeline run 2026-11-04 --force` | reprocess: runs every step again |
| `FAIL_STEP=silver_dispensing@2026-11-03 sbt "runMain etl.Pipeline run …"` | injects a failure |
| `Pipeline status` / `report` / `lineage` | step status per date; revenue reconciliation; lineage |
| `AuditTour`, `EtlVsElt` | audit columns and Delta history; the same transformation done as ETL and as ELT |

## Real results from the course machine
| Measurement | Result |
|---|---|
| First run, 1 Nov | bronze 6,180 → silver 6,150 (30 re-sent rows removed) → gold recomputed 1 Nov |
| Same command again | all six steps ALREADY DONE |
| `--force` | bronze 6,180 (replaced, not doubled); silver inserted 0, updated 0; gold had nothing to recompute |
| Backfill 2–5 Nov with silver failing on 3 Nov | 3 Nov: silver FAILED, both gold steps BLOCKED; 4 and 5 Nov succeeded; exit code 1 |
| Resume (same command) | only 3 Nov's silver and gold ran; everything else ALREADY DONE |
| Late data (6 Nov file) | silver inserted 6,150 (including 150 rows for 3 Nov); gold recomputed **3 Nov and 6 Nov** |
| Re-delivered 4 Nov file | 70 lines changed; reprocessing updated exactly 70 silver rows; 4 Nov revenue 278,904.10 → 236,060.95 |
| Reconciliation | gold = silver revenue on all 7 dates (1,656,916.43 in total) |
| ETL vs ELT | the same 6,150 rows and total; ELT also kept 6,180 raw rows |
| Tests | 4 of 4 passed |

## Troubleshooting
| You see | Fix |
|---|---|
| `FileNotFoundException: no file for …` | the landing file for that date is missing (see Independent A) |
| `ALREADY DONE` when you expected work | add `--force` to reprocess |
| `dependency cycle between …` / `unknown step …` | fix `depends` in `conf/pipeline.json` |
| A new gold table is empty for old dates | affected dates describe *changes*: see the extension below |

## Extension (optional)
Add a `rebuild <step>` command that recomputes a gold table for every event date in silver. A new table (Guided 4) needs this to get its history: the run on 1 Nov produced no rows for `gold.payer_mix`, because that date's latest silver run changed nothing.
