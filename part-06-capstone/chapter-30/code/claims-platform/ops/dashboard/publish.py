"""Creates or updates the Lakeview dashboard 'Claims operations (<env>)' from queries.sql: one table per query.
Usage: python3 ops/dashboard/publish.py dev   (as the deploy identity; prints the dashboard id)"""
import json, re, subprocess, sys, os
env = sys.argv[1]; cat = f"claims_{env}"; here = os.path.dirname(os.path.abspath(__file__))
def cli(*a, body=None):
    r = subprocess.run(["databricks", *a] + (["--json", json.dumps(body)] if body else []), capture_output=True, text=True, cwd="/tmp")
    if r.returncode: sys.exit(r.stderr[:800])
    return json.loads(r.stdout or "{}")
blocks = re.findall(r"-- name: (\w+) \| ([^\n]*)\n(.*?);", open(f"{here}/queries.sql").read(), re.S)
datasets, layout, y = [], [], 0
for name, title, sql in blocks:
    sql = sql.replace("${catalog}", cat).strip()
    cols = [c.strip().split(" AS ")[-1].split(".")[-1] for c in re.split(r",(?![^(]*\))", re.search(r"SELECT (.*?)\s+FROM\s", sql, re.S).group(1))]
    datasets.append({"name": name, "displayName": title, "queryLines": [l + "\n" for l in sql.split("\n")]})
    layout.append({"widget": {"name": f"t_{name}", "queries": [{"name": "main_query", "query": {"datasetName": name,
                   "fields": [{"name": c, "expression": f"`{c}`"} for c in cols], "disaggregated": True}}],
                   "spec": {"version": 1, "widgetType": "table", "encodings": {"columns": [{"fieldName": c, "displayName": c} for c in cols]},
                            "frame": {"showTitle": True, "title": title}}},
                   "position": {"x": 0, "y": y, "width": 6, "height": 6}})
    y += 6
doc = {"datasets": datasets, "pages": [{"name": "ops", "displayName": "Operations", "layout": layout}]}
wh = cli("warehouses", "list", "-o", "json")[0]["id"]
name = f"Claims operations ({env})"
existing = [d for d in cli("api", "get", "/api/2.0/lakeview/dashboards").get("dashboards", []) if d["display_name"] == name]
body = {"display_name": name, "warehouse_id": wh, "serialized_dashboard": json.dumps(doc), "parent_path": "/Workspace/Shared"}
d = cli("api", "patch", f"/api/2.0/lakeview/dashboards/{existing[0]['dashboard_id']}", body=body) if existing else cli("api", "post", "/api/2.0/lakeview/dashboards", body=body)
cli("api", "post", f"/api/2.0/lakeview/dashboards/{d['dashboard_id']}/published", body={"warehouse_id": wh, "embed_credentials": False})
print(f"{name}: {d['dashboard_id']}  ({len(datasets)} datasets: {', '.join(n for n, _, _ in blocks)})  path {d.get('path')}")
