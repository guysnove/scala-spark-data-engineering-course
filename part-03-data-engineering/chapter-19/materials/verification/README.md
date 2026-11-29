# Chapter 19 — Verification record (29 November 2026)

## Environment
- Linux, 2 cores (shared with video rendering); OpenJDK 21.0.12; sbt 1.13.1; Scala 2.13.18
- Spark 4.2.1 local[2] with Delta Lake 4.4.1 and spark-hive (an embedded Derby metastore)
- Apache Airflow 3.3.2, installed with the official constraints file in a Python 3.12 virtual environment
- `airflow standalone`: LocalExecutor, SQLite metadata database, SimpleAuthManager (all admins, local only)
- VS Code (code-server) 1.117 for the code screenshots; Chromium (Playwright) for the Airflow UI screenshots

## Performed
- The jobs: built, run by hand (`Ingest` succeeded; `Reconcile` run out of order failed with exit code 1).
- Airflow:
  - unpause, which created a scheduled run that failed on the sensor timeout;
  - a manual run;
  - a backfill of 4 dates (one quarantine branch, one retry);
  - a run whose file arrived while the sensor waited;
  - a run whose file never arrived;
  - a parameterised run that hit the transform timeout;
  - recovery with `airflow tasks clear`;
  - the CLI status tool, task logs, job records and reports, and UI screenshots.
- Solutions: the DAG integrity test, parsing of the asset-scheduled DAG, `airflow pools list`, `JobStats`, and the Databricks job check.

## Not performed (documented only)
- **Databricks Jobs:** `code/databricks/*.json` were checked structurally (`check_job.py`) but never submitted. No workspace is used.
- **The weekly asset-scheduled DAG:** parsed, not run.
- **Real alert channels:** alerts went to a local `alerts.log` file. No email, chat or paging service was called.
- **Managed Airflow and distributed executors:** described only.

Azure stays documented-only until a spending limit is agreed.

## Findings recorded honestly
- **Concurrency.** In the first rehearsal, `airflow backfill create` ran several dates at once (its default `max_active_runs` is 10). Two Spark jobs collided on the embedded Derby metastore ("Another instance of Derby may have already booted the database"), and `validate` failed on both attempts. Two fixes were made: a `spark_jobs` pool with one slot (`default_args`), and `--max-active-runs 1` on the backfill. The video explains this.
- **Backfill range.** In the same rehearsal, `--to-date 2026-11-06` excluded the 06:00 run of 6 Nov. It is now `--to-date 2026-11-06T06:00:00`.
- **Capture harness.** The harness's `pkill -f airflow…` matched its own shell, so the Airflow home folder was not reset between rehearsals. The patterns now use `[a]irflow`, and the final capture started from a fresh Airflow home and a fresh warehouse.
- **The DAG listing.** The first capture of `airflow dags list` failed to parse the CLI's JSON, because log lines are mixed into its output. It was re-captured from the CLI (no server needed) at the end of the session, so it shows `paused: False`. The video says so.
- **Empty outputs.** `airflow tasks clear` and `cp` printed nothing (empty outputs).
- **Sensor log order.** The sensor log shows a final "Poking" line after "Success criteria met". This is the order of the lines in the log file.
- **Display filtering.** Spark/Hive log noise is filtered by `bin/run-job.sh`, which keeps the job's exit code. Airflow CLI warnings (graphviz) were filtered from some displays.

## Data and sources
- All data is synthetic.
- Case study: SEC press release 2013-222.
