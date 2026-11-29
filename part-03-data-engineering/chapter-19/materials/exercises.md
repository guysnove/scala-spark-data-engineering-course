# Chapter 19 — Exercises

Work with:
- `code/claims-jobs` (the Scala jobs; build with `bin/build.sh`);
- `code/airflow` (`source airflow-env.sh`, then `airflow standalone`).

Solutions are in `code/airflow/tests`, `code/airflow/solutions`, `code/claims-jobs/src/main/scala/solutions` and `code/databricks/solutions`, and in `solutions.md`.

## Guided 1 — Jobs with a contract (done together)
Each stage is a Scala object extending `orch.Job`: one date in, one exit code out, with a record in `ops.job_runs`. Run one with `bin/run-job.sh`, and see what happens when you run it out of order.

## Guided 2 — The DAG (done together)
Read `dags/claims_daily.py`. Identify each of these:
- the sensor;
- the branch;
- the retries;
- the timeouts;
- the pool;
- the trigger rule;
- the failure callback.

## Guided 3 — Operate it (done together)
1. Unpause the DAG.
2. Trigger runs, then backfill 3–6 Nov.
3. Deliver a late file while the sensor waits.
4. Time out a slow transform.
5. Recover a failed run with `airflow tasks clear`.

## Guided 4 — Test the DAG
Write `tests/test_dag_integrity.py` with `DagBag`. Check:
- there are no import errors;
- the tasks and dependencies;
- every task has a retry policy and a timeout;
- the schedule settings and the pool.

## Independent A — Data-aware scheduling
Write a `claims_weekly` DAG scheduled on an `Asset` (the reports) instead of a clock. Check that it parses.

## Independent B — Monitoring from job records
From `ops.job_runs`, report per job:
- runs;
- failures;
- retried attempts;
- average and maximum time.

Then report the total job time per file date.

## Independent C — A Databricks job
Write the weekly summary as a Databricks job definition with a table-update trigger. Check its structure with `databricks/check_job.py`.

This is documented only: no Databricks workspace is used.
