#!/usr/bin/env bash
# sql.sh "<statement>" : runs one SQL statement on the course SQL warehouse (Statement Execution API) and prints a table.
# COLS=a,b,c sql.sh "..." shows only those columns.
if [ -z "${AS_ROLE:-}" ]; then . "$(dirname "$0")/env.sh"; fi      # sql_as.sh sets its own identity
WH=${WAREHOUSE_ID:-$(databricks warehouses list -o json | python3 -c "import sys,json; print(json.load(sys.stdin)[0]['id'])")}
python3 - "$1" "$WH" <<'P'
import json, os, subprocess, sys, time
stmt, wh = sys.argv[1], sys.argv[2]
body = {"statement": stmt, "warehouse_id": wh, "wait_timeout": "50s", "on_wait_timeout": "CONTINUE", "format": "JSON_ARRAY", "disposition": "INLINE"}
r = json.loads(subprocess.run(["databricks", "api", "post", "/api/2.0/sql/statements", "--json", json.dumps(body)], capture_output=True, text=True, cwd="/tmp").stdout)
while r["status"]["state"] in ("PENDING", "RUNNING"):
    time.sleep(3); r = json.loads(subprocess.run(["databricks", "api", "get", f"/api/2.0/sql/statements/{r['statement_id']}"], capture_output=True, text=True, cwd="/tmp").stdout)
if r["status"]["state"] != "SUCCEEDED": print("FAILED:", r["status"].get("error", {}).get("message", "")[:600]); sys.exit(1)
if "columns" not in r.get("manifest", {}).get("schema", {}): print("OK"); sys.exit(0)
cols = [c["name"] for c in r["manifest"]["schema"]["columns"]]; rows = r.get("result", {}).get("data_array", []) or []
keep = [c for c in os.environ.get("COLS", "").split(",") if c]
if keep: idx = [cols.index(c) for c in keep]; cols = keep; rows = [[x[i] for i in idx] for x in rows]
w = [max(len(str(c)), *(len(str(x[i])) for x in rows)) if rows else len(c) for i, c in enumerate(cols)]
print("  ".join(c.ljust(w[i]) for i, c in enumerate(cols))); print("  ".join("-" * x for x in w))
for x in rows: print("  ".join(str(v).ljust(w[i]) for i, v in enumerate(x)))
print(f"({len(rows)} row{'s' if len(rows) != 1 else ''})")
P
