"""lineage.py <catalog.schema.table> [column]: what a table (or one column) was built from and what was built from it,
as recorded automatically by Unity Catalog when jobs, notebooks and queries ran (Lineage Tracking REST API)."""
import json, subprocess, sys
def api(path, body):
    return json.loads(subprocess.run(["databricks", "api", "get", path, "--json", json.dumps(body)], capture_output=True, text=True, check=True).stdout)
def job_name(j):
    r = subprocess.run(["databricks", "jobs", "get", str(j), "-o", "json"], capture_output=True, text=True)
    return json.loads(r.stdout)["settings"]["name"] if r.returncode == 0 else "?"
table = sys.argv[1]
if len(sys.argv) > 2:
    for c in api("/api/2.0/lineage-tracking/column-lineage", {"table_name": table, "column_name": sys.argv[2]}).get("upstream_cols", []):
        print(f"{table}.{sys.argv[2]}  <-  {c['catalog_name']}.{c['schema_name']}.{c['table_name']}.{c['name']}   (recorded {c['lineage_timestamp'][:16]})")
else:
    d = api("/api/2.0/lineage-tracking/table-lineage", {"table_name": table, "include_entity_lineage": True}); jobs = {}
    for side, arrow in (("upstreams", "built from"), ("downstreams", "used by")):
        for x in d.get(side, []):
            t = x.get("tableInfo"); ids = [j["job_id"] for j in x.get("jobInfos", [])]
            for j in ids: jobs.setdefault(j, job_name(j))
            what = f"{t['catalog_name']}.{t['schema_name']}.{t['name']}" if t else "(no table)"
            nb = f", notebook {x['notebookInfos'][0]['notebook_id']}" if x.get("notebookInfos") else ""
            print(f"{arrow:10}  {what:36}  by {', '.join(jobs[j] for j in ids) or '-'}{nb}")
