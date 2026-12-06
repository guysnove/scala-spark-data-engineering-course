"""audit.py [--who role,role] [--category c,c] [--denied] [--action a,a]: reads the Databricks audit events that Azure
diagnostic settings deliver to the audit storage account (one JSON line per event, one blob per hour), and prints
who did what, to which object, with which result. Role names come from ops/roles.txt."""
import argparse, json, os, subprocess, tempfile
HERE = os.path.dirname(os.path.abspath(__file__))
ap = argparse.ArgumentParser(); ap.add_argument("--who", default=""); ap.add_argument("--category", default="unitycatalog,databrickssql,secrets")
ap.add_argument("--denied", action="store_true"); ap.add_argument("--action", default=""); ap.add_argument("--account", default="staudit1a4668")
a = ap.parse_args()
roles = {l.split("=")[1].strip(): l.split("=")[0] for l in open(os.path.join(HERE, "roles.txt")) if "=" in l}
az = lambda *x: subprocess.run(["az", *x, "--account-name", a.account, "--auth-mode", "login", "-o", "json"], capture_output=True, text=True, check=True).stdout
events = []
with tempfile.TemporaryDirectory() as d:
    for c in a.category.split(","):
        for i, b in enumerate(json.loads(az("storage", "blob", "list", "-c", f"insights-logs-{c}", "--query", "[].name"))):
            f = os.path.join(d, f"{c}{i}.json"); az("storage", "blob", "download", "-c", f"insights-logs-{c}", "-n", b, "-f", f, "--no-progress")
            events += [json.loads(l) for l in open(f) if l.strip()]
rows = []
for e in events:
    p = e["properties"]; who = json.loads(e.get("identity") or "{}").get("email", "")
    who = roles.get(who, who); resp = json.loads(p.get("response") or "{}"); code = resp.get("statusCode")
    req = json.loads(p.get("requestParams") or "{}")
    obj = req.get("full_name_arg") or req.get("securable_full_name") or req.get("name") or req.get("scope") or req.get("commandText", "")[:70] or ""
    if a.who and who not in a.who.split(","): continue
    if a.action and p.get("actionName") not in a.action.split(","): continue
    if a.denied and code in (200, None): continue
    msg = resp.get("errorMessage") or ""; i = msg.find("does not have ")
    err = ("no " + msg[i + 14:].split(" to perform")[0].split(". ")[0]) if i >= 0 else msg[:60]
    rows.append((e["time"], who, e["category"], p.get("actionName", ""), (obj + (f"  {req['key']}" if "key" in req else ""))[:70], str(code), err))
rows.sort()
w = [max(len(r[i]) for r in rows) if rows else 4 for i in range(6)]
print("  ".join(h.ljust(w[i]) for i, h in enumerate(["time (UTC)", "who", "category", "action", "object", "status"])) + "  error")
for r in rows: print("  ".join(r[i].ljust(w[i]) for i in range(6)) + "  " + r[6])
print(f"({len(rows)} of {len(events)} events)")
