"""Workflow monitoring from the command line: every run of claims_daily, and the state of each of its tasks.
Uses only the airflow CLI (JSON output).   python tools/status.py"""
import json, subprocess

DAG = "claims_daily"
TASKS = ["wait_for_file", "ingest", "validate", "decide", "transform", "quarantine", "reconcile", "report", "done"]
SHORT = {"success": "ok", "failed": "FAILED", "upstream_failed": "upstr_fail", "skipped": "skipped",
         "running": "running", "queued": "queued", "up_for_retry": "RETRY", "up_for_reschedule": "waiting", None: "-"}


def cli(*args):
    out = subprocess.run(["airflow", *args, "-o", "json"], capture_output=True, text=True).stdout
    lines = [l for l in out.splitlines() if l.startswith("[{") or l.strip() == "[]"]     # skip log lines
    return json.loads(lines[-1]) if lines else []


runs = sorted(cli("dags", "list-runs", DAG), key=lambda r: (r["logical_date"] or "", r["run_id"]))
print(f"{'logical date':<17} {'run type':<10} {'state':<8} " + " ".join(f"{t[:9]:<9}" for t in TASKS))
for r in runs:
    st = {t["task_id"]: t["state"] for t in cli("tasks", "states-for-dag-run", DAG, r["run_id"])}
    kind = r["run_id"].split("__")[0]
    print(f"{(r['logical_date'] or '')[:16]:<17} {kind:<10} {r['state']:<8} " + " ".join(f"{str(SHORT.get(st.get(t), st.get(t)))[:9]:<9}" for t in TASKS))
