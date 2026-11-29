# Chapter 16 — Verification record (29 November 2026)

## Environment
- Linux, 2 cores (shared with video rendering)
- OpenJDK 21.0.12, sbt 1.13.1, Scala 2.13.18
- Spark 4.2.1 local[2]; Delta Lake 4.4.1; spark-hive (a local Derby metastore); ScalaTest 3.2
- VS Code (code-server) 1.117 with Metals

## Performed
Every program was run for real:
- `MakeClaims`, `Profile`, `Duplicates`, `ContractCheck` and `sbt test` (3 of 3 passed);
- `QualityPipeline` for 2026-11-01, -02 and -03, then `report`;
- `Remediation repair`, `release 2026-11-02` (run twice within one program run) and `constraints`;
- the four solutions.

The outputs are in `chapter_runs.log` and `solutions_run.log`. The pipeline runs were captured twice from a clean warehouse, and the outputs were identical: the data generator is deterministic.

## Not performed (documented only)
- Alerts are written to `data/alerts/*.json` and `dq.alerts`. No chat, paging or webhook service was called.
- Deequ, Great Expectations, Soda, Databricks expectations and ODCS appear as an overview from their documentation. They were not run.

Azure stays documented-only until a spending limit is agreed.

## Findings recorded honestly
- Profiling with every field read as text makes `min` and `max` lexicographic. `billed` showed a minimum of 100.09 and a maximum of 999.62, although the values run from about 20 to over 2,000. The video points this out.
- The batch-2 profile counts 20,051 distinct `claim_id` values. The 51 claims re-sent under new ids pass every rule. Only the attribute-matching check (`Duplicates`, Independent B) finds them.
- The pipeline appends, so re-running a batch would duplicate its metrics. Release uses a MERGE and is idempotent: 17,568 rows inserted, then 0. Making `run` idempotent is left as an optional extension and is stated in the workbook.
- The quarantine examples in `report` are about 330 characters wide. The video shows them re-laid out as a table, with the same values; the verbatim output is in `chapter_runs.log`.
- Spark, Hive and Delta WARN/ERROR log lines and stack traces were filtered from the terminal displays. The constraint violation's own message line is kept. Program output is otherwise unchanged.

## Data and sources
- All data is synthetic: no real patients, providers or diagnosis codes.
- Case study (Reinhart–Rogoff, 2013): see `../resources.md`. The critique and the authors' response are both cited, and the video takes no side in the economic debate.
