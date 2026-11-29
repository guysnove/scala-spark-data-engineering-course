# Chapter 19 Workbook — Workflow Orchestration and Scheduling

- **Video:** `Chapter_19_Workflow_Orchestration_and_Scheduling.mp4`
- **Code:**
  - `code/claims-jobs`: Scala/Spark jobs in package `orch`, one main per stage, run by `bin/run-job.sh`.
  - `code/airflow`: the DAG, tests, tools and solutions.
  - `code/databricks`: job definitions, documented only.
- **Versions:** Apache Airflow 3.3.2 (Python 3.12 virtual environment), Spark 4.2.1, Delta Lake 4.4.1, Scala 2.13.18, Java 21.
- **No PySpark.** The DAG is Python because that is Airflow's language. All data processing happens in the Scala jobs.

## Setup
1. `cd code/claims-jobs && bin/build.sh`, then `bin/run-job.sh orch.MakeFeed`.
2. Install Airflow in its own virtual environment:
   ```
   uv venv -p 3.12 ~/airflow-env/.venv
   VIRTUAL_ENV=~/airflow-env/.venv uv pip install "apache-airflow==3.3.2" \
     -c https://raw.githubusercontent.com/apache/airflow/constraints-3.3.2/constraints-3.12.txt
   ```
3. Initialise Airflow:
   ```
   cd code/airflow && source airflow-env.sh
   airflow db migrate
   airflow connections create-default-connections
   airflow pools set spark_jobs 1 "one Spark job at a time"
   ```
4. Run `airflow standalone`. The UI is at http://localhost:8080. `SIMPLE_AUTH_MANAGER_ALL_ADMINS` is set for local learning only, never for production.

## Learning objectives
- Orchestration versus scheduling versus data processing. DAGs and kinds of dependency.
- Airflow's parts:
  - scheduler, DAG processor, executor, triggerer;
  - API server and UI;
  - metadata database.
- Operators, `@task.branch`, `FileSensor` (reschedule mode, timeout), `EmptyOperator` with a trigger rule.
- Logical dates in Airflow 3. Cron schedules, `catchup=False`, params and conf.
- Retries (transient errors only), `execution_timeout`, pools, `max_active_runs`.
- Backfills (`airflow backfill create`, with an inclusive end time and `--max-active-runs`).
- Recovery with `airflow tasks clear`. Monitoring through the CLI, the UI and job records. Alerts through `on_failure_callback`.
- Databricks Jobs: tasks, `depends_on`, condition tasks, Quartz schedules, file and table triggers (documented).

## Real results from the course machine
| Run (logical date → file) | Outcome |
|---|---|
| scheduled 29 Nov → 28 Nov file | the sensor timed out (no such file); downstream upstream_failed; alert |
| manual 2 Nov → 1 Nov | success |
| backfill 3, 5, 6 Nov → files 2, 4, 5 Nov | success; on 5 Nov, reconcile attempt 1 failed (planted transient error) and attempt 2 succeeded |
| backfill 4 Nov → file 3 Nov | validate FAIL (5.78% invalid) → quarantine; transform, reconcile and report skipped; run success |
| manual 7 Nov → 6 Nov file, delivered after 45 s | the sensor rescheduled until the file arrived; success |
| manual 8 Nov → 7 Nov file (not delivered) | the sensor timed out; alert |
| manual 2 Nov 07:00, conf transform_sleep=200 | transform killed at its 150 s timeout; alert |
| 8 Nov after delivering the file + `airflow tasks clear` | success |

## Troubleshooting
| You see | Fix |
|---|---|
| tasks stay `queued` | is the `spark_jobs` pool created? `airflow pools list` |
| `Another instance of Derby may have already booted the database` | two Spark jobs ran at once: use the pool and `--max-active-runs 1` |
| a backfill skipped the last day | `--to-date` is a timestamp: our runs are at 06:00, so end at `…T06:00:00` |
| port 8080 already in use | an old `airflow api-server` is still running: stop it first |
| the sensor fails at once | `airflow connections create-default-connections` (it uses `fs_default`) |
