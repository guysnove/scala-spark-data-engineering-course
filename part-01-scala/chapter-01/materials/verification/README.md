# Chapter 1 — Verification record

What was actually run, where, and what was only described. Prepared 27 November 2026.

## Environment
Linux container, 2 CPU cores, 7 GB RAM · OpenJDK 21.0.12 · sbt launcher 1.13.1 · Scala 2.13.18 · Apache Spark 4.2.1 · Delta Lake 4.4.1 · SQLite 3 · VS Code (code-server) 1.117 with a Scala syntax-highlighting grammar.
The Metals extension could not be installed in the recording environment (its download host was blocked); it is not used in this chapter's videos. Chapter 2 covers installing it.

## Performed (real runs; outputs shown in the video were captured from these runs)
| Item | Command | Result |
|---|---|---|
| Hello program | `sbt run` (hello) | `3 orders at 25 each: 75` |
| Bytecode | `od`, `javap -c`, `java -cp … Hello` | class file starts `ca fe ba be`; `imul` present; runs on plain Java |
| Money demo | `sbt "runMain Money"` | Double ≠ 0.3; BigDecimal exact |
| Synthetic data | `sbt "runMain retail.GenerateData data"` | 1,047,860 sales, 6,250 broken, seed 42 |
| SQLite | `make_shop_db.sql`, `revenue_by_region.sql` | 146,226 rows; raw totals per region |
| Pipeline, first version | `RetailPipeline.v1.scala` | **failed** with `SparkDateTimeException [CANNOT_PARSE_TIMESTAMP]` — kept in the video on purpose |
| Pipeline, fixed | `sbt "runMain retail.RetailPipeline data"` | arrived 1,050,016 · clean 1,041,610 · set aside 6,263 |
| Peek | `sbt "runMain retail.Peek data"` | schemas, quarantine examples, 2,156 duplicated ids, Delta history v0 |
| Spark SQL | `sbt "runMain retail.SqlDemo data"` | identical to gold totals |
| Parallel demo | `ParallelDemo data 1` / `data 2` | ≈5.9 s / ≈4.2–4.4 s (runs 2–3) |
| Spark UI | screenshots during the 2-core run | jobs, stage 7 event timeline, stages, executors |
| Profiling | `bash profile.sh` | 146,227 lines; 143 / 414 / 305 / 329 |
| Solutions | see `solutions_run.log`, `guided4_sqlite.txt`, `independentA_sqlite.txt` | all as in `solutions.md` |

## Not performed (described or illustrated only)
- Everything on Azure / Databricks (the "same pipeline on Azure Databricks" diagram is a plan; no cloud resources were created and nothing was charged).
- The cluster diagram (driver, cluster manager, executors) and the partition/shuffle/join/row-vs-column animations are **conceptual illustrations**, built from the real demo's numbers where stated.
- "Why one machine runs out" figures are arithmetic (200 MB/s assumed), not measurements.
- Case studies are reported from published sources (see `resources.md`).

## Known differences you may see
- Timings depend on your machine. Counts and totals must match exactly (fixed seed).
- Spark prints extra WARN lines on some systems (hostname, native Hadoop library); they are harmless.
