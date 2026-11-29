# Chapter 19 — Solutions

These are real runs from 29 Nov 2026. The full logs are in `verification/`.

## Guided 1–3 (done together)
See the video, `verification/chapter_runs.log` (sections `j_*` and `a_*`), `verification/alerts.log`, and the UI screenshots in `verification/airflow-ui/`.

## Guided 4 — `airflow/tests/test_dag_integrity.py`
```
PASSED test_no_import_errors
PASSED test_shape
PASSED test_every_task_has_a_timeout_and_a_retry_policy
PASSED test_schedule_and_concurrency
1 DAG(s), 9 tasks; import errors: 0
```

## Independent A — `airflow/solutions/claims_weekly.py`
```
import errors: 0
claims_weekly | schedule: AssetTriggeredTimetable | tasks: ['weekly_summary']
```
To activate it:
1. Add `outlets=[REPORTS]` to the daily DAG's `report` task.
2. Copy `claims_weekly.py` into `dags/`.

It was parsed, not run.

## Independent B — `claims-jobs/src/main/scala/solutions/JobStats.scala`
```
|transform |6   |0     |0               |44.4 |48.0 |
|reconcile |7   |1     |1               |38.8 |48.1 |
…
|2026-11-03|63.0       |SUCCEEDED  |3       |      (quarantined after validation)
```
A job that Airflow kills on a timeout cannot record its own failure in `ops.job_runs`. Airflow's records cover that gap.

## Independent C — `databricks/solutions/claims_weekly.job.json`
```
claims_weekly: 2 tasks, order weekly_summary -> notify; trigger: table update; max_concurrent_runs 1
structure OK (not run: no Databricks workspace is used in this course)
```
