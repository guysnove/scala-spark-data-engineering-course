"""A structural check for a Databricks job definition, without a workspace: valid JSON, unique task keys, every
dependency points to a real task, and no cycles. Prints the order, retries and timeouts.
    python3 check_job.py claims_daily.job.json"""
import json, sys

job = json.load(open(sys.argv[1]))
tasks = {t["task_key"]: t for t in job["tasks"]}
assert len(tasks) == len(job["tasks"]), "duplicate task_key"
deps = {k: [d["task_key"] for d in t.get("depends_on", [])] for k, t in tasks.items()}
for k, ds in deps.items():
    for d in ds:
        assert d in tasks, f"{k} depends on unknown task {d}"
order, todo = [], dict(deps)
while todo:
    ready = sorted(k for k, ds in todo.items() if all(d in order for d in ds))
    assert ready, f"cycle among {sorted(todo)}"
    order += ready
    for k in ready: del todo[k]
trigger = job.get("schedule", {}).get("quartz_cron_expression") or ("table update" if "table_update" in job.get("trigger", {}) else "none")
print(f"{job['name']}: {len(tasks)} tasks, order {' -> '.join(order)}; trigger: {trigger}; max_concurrent_runs {job.get('max_concurrent_runs')}")
for k in order:
    t = tasks[k]; kind = next(x for x in t if x.endswith("_task"))
    print(f"  {k:<15} {kind:<16} after {deps[k] or '-'}  retries {t.get('max_retries', 0)}  timeout {t.get('timeout_seconds', '-')}  {('run_if ' + t['run_if']) if 'run_if' in t else ''}")
print("structure OK (not run: no Databricks workspace is used in this course)")
