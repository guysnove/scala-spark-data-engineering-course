"""record_run.py <run_id> <out_dir>: saves a job run as recorded by Databricks (Jobs API) and each task's output,
so the video can show runs that were paid for once, without running them again."""
import json, os, subprocess, sys
run_id, out = sys.argv[1], sys.argv[2]; os.makedirs(out, exist_ok=True)
db = lambda *a: json.loads(subprocess.run(["databricks", *a, "-o", "json"], capture_output=True, text=True, check=True).stdout)
r = db("jobs", "get-run", run_id); ms = lambda x: __import__("datetime").datetime.fromtimestamp(x / 1000).strftime("%Y-%m-%d %H:%M:%S")
rec = {"run_id": r["run_id"], "job": r.get("run_name"), "start": ms(r["start_time"]), "end": ms(r["end_time"]),
       "result": r["state"].get("result_state"), "cluster": (r["tasks"][0].get("cluster_instance") or {}).get("cluster_id"), "tasks": []}
for t in sorted(r["tasks"], key=lambda t: t["start_time"]):
    o = db("jobs", "get-run-output", str(t["run_id"]))
    rec["tasks"].append({"task": t["task_key"], "start": ms(t["start_time"]), "end": ms(t["end_time"]), "setup_s": t.get("setup_duration", 0) // 1000,
                         "run_s": t.get("execution_duration", 0) // 1000, "result": t["state"].get("result_state"),
                         "error": o.get("error"), "logs": o.get("logs")})
json.dump(rec, open(f"{out}/{run_id}.json", "w"), indent=1); print(f"saved {out}/{run_id}.json: {rec['job']} {rec['result']}")
