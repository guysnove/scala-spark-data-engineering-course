"""Pulls the real records of every Chapter 26 job run back from Databricks: task timings from the Jobs API and the driver's
stdout from the cluster log volumes. Writes recorded/runs/<run_id>.json and recorded/logs/<cluster_id>.stdout.txt.
Run with ops/env.sh sourced. Reads only; changes nothing in the workspace."""
import json, os, subprocess, datetime
HERE = os.path.dirname(os.path.abspath(__file__)); os.makedirs(f"{HERE}/runs", exist_ok=True); os.makedirs(f"{HERE}/logs", exist_ok=True)
def db(*a): return subprocess.run(["databricks", *a], capture_output=True, text=True).stdout
runs = json.loads(db("api", "get", "/api/2.2/jobs/runs/list?limit=25&expand_tasks=true")).get("runs", [])
for r in sorted(runs, key=lambda r: r["start_time"]):
    full = json.loads(db("jobs", "get-run", str(r["run_id"]), "-o", "json"))
    ts = lambda ms: datetime.datetime.fromtimestamp(ms / 1000).strftime("%Y-%m-%d %H:%M:%S") if ms else ""
    rec = {"run_id": r["run_id"], "job": r["run_name"], "start": ts(full["start_time"]), "end": ts(full.get("end_time")),
           "result": full["state"].get("result_state"), "tasks": []}
    for t in sorted(full["tasks"], key=lambda t: t["start_time"]):
        rec["tasks"].append({"task": t["task_key"], "start": ts(t["start_time"]), "end": ts(t.get("end_time")),
                             "setup_s": round(t.get("setup_duration", 0) / 1000), "run_s": round(t.get("execution_duration", 0) / 1000),
                             "result": t["state"].get("result_state"), "cluster": t.get("cluster_instance", {}).get("cluster_id")})
    json.dump(rec, open(f"{HERE}/runs/{r['run_id']}.json", "w"), indent=1)
    cl = rec["tasks"][0]["cluster"]; cat = "claims_prod" if "prod" in r["run_name"] else "claims_dev"
    out = f"{HERE}/logs/{cl}.stdout.txt"
    if cl and not os.path.exists(out):
        files = sorted(l.split()[-1] for l in db("fs", "ls", f"dbfs:/Volumes/{cat}/ops/logs/{cl}/driver/").split("\n") if l.startswith("stdout"))
        files = sorted(files, key=lambda f: (f != "stdout", f))                      # rotated files first, then the live one
        files = [f for f in files if f != "stdout"] + (["stdout"] if "stdout" in files else [])
        text = ""
        for f in files:
            subprocess.run(["databricks", "fs", "cp", "--overwrite", f"dbfs:/Volumes/{cat}/ops/logs/{cl}/driver/{f}", "/tmp/_part.txt"], capture_output=True)
            text += open("/tmp/_part.txt").read()
        open(out, "w").write(text)
    print(rec["start"], rec["job"], rec["result"], f"{len(rec['tasks'])} tasks", cl)
