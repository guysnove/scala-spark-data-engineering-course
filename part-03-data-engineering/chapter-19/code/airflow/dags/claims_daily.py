"""Chapter 19: orchestrate the claims pipeline with Apache Airflow.

Airflow decides WHAT runs, WHEN, in WHICH ORDER, and what happens on failure.
The data processing itself happens in the Scala/Spark jobs (bin/run-job.sh), never in this file.
"""
from datetime import datetime, timedelta
import json, os

from airflow.sdk import DAG, Param, task
from airflow.providers.standard.operators.bash import BashOperator
from airflow.providers.standard.operators.empty import EmptyOperator
from airflow.providers.standard.sensors.filesystem import FileSensor

JOBS = os.environ.get("CLAIMS_JOBS_HOME", "/home/claude/course3/ws/ch19/claims-jobs")
ALERTS = os.path.join(JOBS, "data", "alerts.log")
# Airflow 3: a run's logical date is when it is scheduled to start. The run at 06:00 on 2 Nov processes the 1 Nov file.
FILE_DATE = "{{ macros.ds_add(ds, -1) }}"


def alert(context):
    """on_failure_callback: what a chat or paging integration would receive. Here: one JSON line in a file."""
    ti = context["task_instance"]
    line = {"dag": ti.dag_id, "task": ti.task_id, "logical_date": context["ds"], "try": ti.try_number, "run_id": ti.run_id,
            "error": str(context.get("exception"))[:160]}
    with open(ALERTS, "a") as f:
        f.write(json.dumps(line) + "\n")


def job(task_id, cls, extra="", **kw):
    """One Spark job as one task: the job's exit code is the task's success or failure."""
    return BashOperator(task_id=task_id, bash_command=f"{JOBS}/bin/run-job.sh orch.{cls} {FILE_DATE} {extra}", **kw)


with DAG(
    dag_id="claims_daily",
    description="ingest -> validate -> transform -> reconcile -> report, once a day",
    schedule="0 6 * * *",                       # every day at 06:00 UTC, for the previous day's file
    start_date=datetime(2026, 11, 2),
    catchup=False,                              # don't create runs for the past automatically: backfill explicitly
    max_active_runs=1,                          # one day at a time: the jobs share an embedded metastore
    default_args={
        "retries": 1,
        "retry_delay": timedelta(seconds=15),
        "execution_timeout": timedelta(minutes=5),
        "on_failure_callback": alert,
        "pool": "spark_jobs",                   # one Spark job at a time, across ALL runs (backfills too)
    },
    params={"transform_sleep": Param(0, type="integer", minimum=0, description="seconds: simulate a slow transform")},
    tags=["course", "chapter-19"],
) as dag:
    wait_for_file = FileSensor(
        task_id="wait_for_file", filepath=f"{JOBS}/data/landing/claims_{FILE_DATE}.csv",
        poke_interval=10, timeout=90, mode="reschedule", retries=0)
    ingest = job("ingest", "Ingest")
    validate = job("validate", "Validate", do_xcom_push=True)     # the last line of output (QUALITY=…) goes to XCom

    @task.branch
    def decide(quality_line: str):
        """Conditional execution: publish on PASS or WARN, quarantine on FAIL."""
        return "quarantine" if "QUALITY=FAIL" in quality_line else "transform"

    transform = job("transform", "Transform", extra="--sleep {{ params.transform_sleep }}",
                    execution_timeout=timedelta(seconds=150), retries=0)
    reconcile = job("reconcile", "Reconcile", retries=2)
    report = job("report", "Report")
    quarantine = job("quarantine", "Quarantine")
    done = EmptyOperator(task_id="done", trigger_rule="none_failed_min_one_success")

    wait_for_file >> ingest >> validate
    decide(validate.output) >> [transform, quarantine]
    transform >> reconcile >> report >> done
    quarantine >> done
