import json, glob, os, datetime
from common import *

SP = "Cloud performance and cost"
RUNS_ = [json.load(open(f)) for f in glob.glob(os.path.join(HERE, "..", "recorded", "runs", "*.json"))]
RUNS_.sort(key=lambda r: r["start"])
def _mins(r): return (datetime.datetime.fromisoformat(r["end"]) - datetime.datetime.fromisoformat(r["start"])).total_seconds() / 60
VM, DBU_RATE, DBU_PER_H = 0.226, 0.30, 1.0                     # $/h list price D4ds_v5 East US 2; $/DBU Jobs Premium; ~DBU/h (D4s v5 is listed at 1)
TOTAL_MIN = sum(_mins(r) for r in RUNS_)

SCENES = [
{"type": "table", "section": SP, "title": "Where the time went: six real job runs", "cols": ["Started (1 Dec)", "Job", "Cluster start", "Task time", "Total"], "widths": [2.4, 3.2, 2.2, 2.0, 1.8],
 "rows": [[r["start"][11:16], r["job"].replace("claims-pipeline-", ""), f'{r["tasks"][0]["setup_s"]} s', f'{sum(t["run_s"] for t in r["tasks"])} s', f"{_mins(r):.1f} min"] for r in RUNS_],
 "steps": [
  {"say": "Cloud performance starts before your code runs. Six real job runs, from the Jobs A P I's own records. The first one waited six hundred twenty three seconds for its cluster: more than ten minutes. Azure had to find capacity for the machine; we had already seen that size sold out once.", "show": ["r1"]},
  {"say": "Every later run: about a hundred twelve seconds of cluster start. Then the work: four to eight minutes of tasks, most of it the probe and three days of pipeline; the benchmark runs are the long ones, with their deliberately slow variants.", "show": ["r2", "r3", "r4", "r5", "r6"]},
  {"say": "So for a small daily job, cluster start can be a third of the run. Ways to reduce it: pools of pre started machines, serverless jobs, or simply scheduling with enough slack. You pay for start up time too: the machine is billed from the moment it exists."},
 ]},
{"type": "table", "section": SP, "title": "Inside one day: where the pipeline spends its 30 seconds", "cols": ["Phase", "Day 1", "Day 2", "Day 3", "Day 3 re-run"], "widths": [3.0, 1.8, 1.8, 1.8, 2.2],
 "rows": [], "_fill": True,
 "steps": [
  {"say": "Inside one day, from the last dev run's own timings. Bronze, writing the raw file to Delta; MERGE into silver; gold; quarantine; counting. MERGE and the bronze write dominate. Day one is slowest, at forty six seconds: the first Spark work on a fresh cluster pays for warming up the JVM and the code.", "show": ["r1", "r2", "r3"]},
  {"say": "Validation is lazy: building it takes about a second, and the rules actually run during the count, three to seven seconds together for three hundred thousand rows. If this pipeline ever needs to be faster, the first place to look is the writes, not the rules: exactly what Chapters Twenty One and Twenty Two taught us to measure.", "show": ["r4", "r5", "r6", "r7"]},
 ]},
{"type": "table", "section": SP, "title": "What it cost: an estimate from real run times", "cols": ["Item", "Usage", "Rate (list)", "Estimate"], "widths": [3.4, 2.6, 3.4, 1.8],
 "rows": [["job clusters (6 runs)", f"{TOTAL_MIN:.0f} min", "$0.226/h VM + ~1 DBU/h × $0.30", f"${TOTAL_MIN / 60 * (VM + DBU_RATE * DBU_PER_H):.2f}"],
          ["test cluster + one stockout", "~10 min", "same", "~$0.09"],
          ["SQL warehouse 2X-Small", "~10 sessions × ≤ 6 min", "4 DBU/h × $0.70", "≤ $2.80"],
          ["storage, Azure SQL (free offer)", "< 1 GB; one table", "pennies; $0", "< $0.10"],
          ["total, Chapter 26", "", "", "≈ $3"]],
 "steps": [
  {"say": "And cost, estimated from those real run times and list prices. All six job runs together: about sixty four minutes of one machine, roughly fifty cents. A test cluster, a few cents more.", "show": ["r1", "r2"]},
  {"say": "The SQL warehouse is the biggest item: it's the most expensive per hour, and each session runs at least until its five minute auto stop. At most about three dollars for every query in this chapter. Storage and the free Azure SQL: pennies.", "show": ["r3", "r4"]},
  {"say": "About three dollars in total, of our one hundred dollar cap. Note what this is: an estimate from list prices. Azure's own cost report, which lags by up to a day, is the authority; we'll check it against this estimate in the next chapter. The lesson that matters more: a job cluster costs cents; forgetting an all purpose cluster, or an always on NAT gateway, costs dollars every day.", "show": ["r5"]},
 ]},
{"type": "cards", "section": SP, "title": "Controlling cloud cost: habits that worked here", "cols": 2,
 "cards": [{"head": "Price it before you create it", "body": "List every resource, how it's billed, and what idle costs. The NAT gateway was found by reading the workspace's settings.", "color": "blue"},
           {"head": "Job clusters, not interactive ones", "body": "Created per run, deleted after. Half the DBU rate of all-purpose compute, and nothing left running.", "color": "green"},
           {"head": "Auto-stop everything that can idle", "body": "SQL warehouse: 5 minutes. Azure SQL: pauses on the free offer. No cluster without auto-termination.", "color": "orange"},
           {"head": "One resource group, tagged", "body": "Every resource tagged course and chapter; one group to review, cost and delete. Cost Management reads the tags.", "color": "purple"}],
 "steps": [
  {"say": "Four habits kept this chapter at a few dollars. Price everything before you create it, including what it costs while idle: that's how we caught the NAT gateway. And use job clusters for scheduled work: created per run, deleted after, at half the D B U rate.", "show": ["c1", "c2"]},
  {"say": "Auto stop everything that can sit idle: the warehouse after five minutes; Azure SQL pauses by itself on the free offer. And keep everything in one resource group, tagged with course and chapter, so it can be reviewed, costed and deleted together.", "show": ["c3", "c4"]},
 ]},
]

# fill the phase table from the last dev run's driver log
_rows = {}
for l in open(os.path.join(HERE, "..", "recorded", "logs", "1201-192806-wcvvejej.stdout.txt")):
    if '"event":"done"' in l:
        d = json.loads(l[l.index("{"):]); col = d["day"][-2:] + ("r" if d["run"].endswith("rerun") else "")
        for k, v in d.items():
            if k.endswith("_ms") and k != "total_ms": _rows.setdefault(k[:-3], {})[col] = v
        _rows.setdefault("total", {})[col] = d["total_ms"]
_order = ["bronze", "merge", "gold", "quarantine", "count", "validate", "total"]
SCENES[1]["rows"] = [[k, *[f'{_rows[k][c] / 1000:.1f} s' for c in ("01", "02", "03", "03r")]] for k in _order]
del SCENES[1]["_fill"]
