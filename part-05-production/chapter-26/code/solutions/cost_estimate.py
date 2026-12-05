"""Exercise C (solution): what would this pipeline cost to run every day? Uses the real run records (recorded/runs/*.json)
and list prices (East US 2, December 2026): D4ds_v5 $0.226/h, Jobs Compute Premium $0.30/DBU, ~1 DBU/h for this size.
An estimate, not a bill: Azure Cost Management is the authority."""
import glob, json, os, datetime
VM, DBU, DBU_PER_H = 0.226, 0.30, 1.0
here = os.path.dirname(os.path.abspath(__file__))
runs = sorted((json.load(open(f)) for f in glob.glob(os.path.join(here, "..", "..", "recorded", "runs", "*.json"))), key=lambda r: r["start"])
per_h = VM + DBU * DBU_PER_H
print(f"{'run':18} {'job':22} {'minutes':>8} {'cost':>7}")
for r in runs:
    m = (datetime.datetime.fromisoformat(r["end"]) - datetime.datetime.fromisoformat(r["start"])).total_seconds() / 60
    print(f"{r['start'][5:16]:18} {r['job']:22} {m:8.1f} {m / 60 * per_h:7.3f}")
prod = [r for r in runs if r["job"].endswith("prod")][0]
m = (datetime.datetime.fromisoformat(prod["end"]) - datetime.datetime.fromisoformat(prod["start"])).total_seconds() / 60
print(f"\nprod job, 3 days of input: {m:.1f} min = ${m / 60 * per_h:.3f} per run")
daily = m / 3 + prod["tasks"][0]["setup_s"] / 60 * (2 / 3)   # one day of input per run: the cluster start is paid every run
print(f"one day of input per run (cluster start paid each time): ~{daily:.1f} min = ${daily / 60 * per_h:.3f} per run")
print(f"every day for 30 days: ${30 * daily / 60 * per_h:.2f} a month  (+ storage, + any SQL warehouse use)")
