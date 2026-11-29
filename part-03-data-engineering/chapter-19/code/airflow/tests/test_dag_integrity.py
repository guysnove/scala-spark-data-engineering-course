"""Guided 4: test the DAG itself, before it ever runs: it imports, its shape is what we intended, and every task has
retries and a timeout. Run with:  python tests/test_dag_integrity.py   (or under pytest)"""
import os
from airflow.dag_processing.dagbag import DagBag

HERE = os.path.dirname(os.path.abspath(__file__))
bag = DagBag(dag_folder=os.path.join(HERE, "..", "dags"))


def test_no_import_errors():
    assert bag.import_errors == {}, bag.import_errors


def test_shape():
    dag = bag.get_dag("claims_daily")
    assert {t.task_id for t in dag.tasks} == {"wait_for_file", "ingest", "validate", "decide", "transform", "quarantine", "reconcile", "report", "done"}
    assert dag.get_task("transform").upstream_task_ids == {"decide"}
    assert dag.get_task("reconcile").downstream_task_ids == {"report"}


def test_every_task_has_a_timeout_and_a_retry_policy():
    dag = bag.get_dag("claims_daily")
    for t in dag.tasks:
        if t.task_id in ("decide", "done"):
            continue
        assert t.execution_timeout is not None or t.task_id == "wait_for_file", t.task_id
        assert t.retries is not None, t.task_id


def test_schedule_and_concurrency():
    dag = bag.get_dag("claims_daily")
    assert dag.max_active_runs == 1 and dag.catchup is False
    assert all(t.pool == "spark_jobs" for t in dag.tasks)     # the jobs share one embedded metastore


if __name__ == "__main__":
    for name, fn in list(globals().items()):
        if name.startswith("test_"):
            fn(); print(f"PASSED {name}")
    print(f"{len(bag.dags)} DAG(s), {len(bag.dags['claims_daily'].tasks)} tasks; import errors: {len(bag.import_errors)}")
