from common import *

SP = "Performance and capacity"

SCENES = [
term(SP, "A performance regression?", "perf_runlog", [
  {"say": "Back to the duration warning. Every daily load of day four or five took fifty two to fifty six seconds, while days two and three took twenty six to thirty. Is version one point four slower? Did something regress?", "show": ["l1"]},
  {"say": "Look at day one: forty nine point six seconds, in the same deployment run as days two and three. Same code, same data size. What's different about day one?"},
 ], label=INCLAB, width=124),
term(SP, "Where the extra time went", "perf_phases", [
  {"say": "The stage metrics, step by step, day three against day four. The bronze step: four point four seconds, against thirteen point seven. It reads the CSV file and writes the day to Delta, the first real work on the cluster.", "show": ["l1"]},
 ], label=INCLAB, width=110),
{"type": "compare", "section": SP, "title": "Cold runs and warm runs",
 "left": {"head": "Cold: the first work on a new cluster", "color": "orange", "items": ["the JVM hasn't compiled the hot code yet", "nothing cached: table metadata, file listings", "every daily load (a new cluster each run)", "day 1 of the 3-day job"]},
 "right": {"head": "Warm: later work on the same cluster", "color": "blue", "items": ["compiled code, cached metadata", "days 2 and 3 of the 3-day job", "≈ half the time, for the same work", "our baseline came from these"]},
 "steps": [
  {"say": "The answer: cold and warm runs. The first work on a new cluster is slow. The Java virtual machine hasn't yet compiled the code that runs most, and nothing is cached: table metadata, file listings. Every daily load starts a new cluster, so every daily load is cold, like day one.", "show": ["L"]},
  {"say": "Days two and three ran on a cluster that was already warm, and took about half the time. Our duration baseline came from those warm days. So the warning compared a cold run with warm runs. Not a regression in the code: an unfair comparison. The fix is to compare like with like, and that's exercise B.", "show": ["R"]},
 ]},
{"type": "cards", "section": SP, "title": "Catching real performance regressions", "cols": 3,
 "cards": [{"head": "Budgets in tests", "body": "Assert the plan's shape: no extra shuffle, no spill. Runs on every change.", "color": "blue"},
           {"head": "Metrics per run", "body": "Compare stage metrics before and after a release, like with like.", "color": "green"},
           {"head": "A threshold that alerts", "body": "The duration check: a run 1.5× slower than its own kind's median.", "color": "orange"}],
 "steps": [
  {"say": "Real regressions do happen, usually after a code change. Three ways to catch them. First, budgets in tests: our listener test asserts that an aggregation uses at most two shuffle stages, and it fails when someone adds an unnecessary repartition. It runs in seconds, on every change, before anything is deployed.", "show": ["c1"]},
  {"say": "Second, stage metrics kept for every run, so you can compare a step before and after a release. And third, a threshold that alerts, like our duration check, once it compares like with like.", "show": ["c2", "c3"]},
 ]},
term(SP, "Resource utilization: one daily load", "perf_util", [
  {"say": "How busy was the machine? One daily load: fifty four stages, a hundred and twenty two tasks, fifty two point seven seconds of executor time. The cluster has four cores, and the load took fifty six seconds, so the cores were busy about twenty three percent of the time.", "show": ["l1"]},
  {"say": "Of that executor time, only twenty eight seconds was CPU: about half the time, tasks were waiting, mostly on storage. Garbage collection, three and a half seconds. The largest task needed two hundred and sixty four megabytes, and nothing spilled to disk. This machine is far bigger than this job needs."},
 ], label=INCLAB, width=124),
{"type": "table", "section": SP, "title": "Where a daily run's time goes (Jobs API)", "cols": ["", "Cluster start", "Load", "Monitor"], "widths": [3.4, 3.0, 3.0, 3.0],
 "rows": [["day 4 (first load)", "111 s", "89 s", "20 s"],
          ["day 4 (final reload)", "111 s", "93 s", "20 s"],
          ["day 5, first attempt", "411 s", "46 s (failed)", "-"],
          ["day 5 (second repair)", "111 s", "106 s", "20 s"]],
 "steps": [
  {"say": "And the time a run is billed for. From the Jobs API: about a hundred and eleven seconds to start the cluster, ninety for the load, twenty for the monitor. Once, the start took four hundred and eleven seconds. For a short daily job, starting the cluster is about half of what we pay for, and the biggest source of delay.", "show": ["r1", "r2", "r3", "r4"]},
 ]},
{"type": "cards", "section": SP, "title": "Cluster configuration and autoscaling (documented, not measured here)", "cols": 2,
 "cards": [{"head": "Today: one fixed node", "body": "The cluster policy allows one Standard_D4ds_v5, single node. Right for 300,000 rows a day.", "color": "blue"},
           {"head": "Autoscaling", "body": "A job cluster with min and max workers: Databricks adds workers when tasks queue, removes idle ones.", "color": "green"},
           {"head": "Pools", "body": "Keep a few idle VMs ready, so clusters start in seconds. You pay for the idle VMs.", "color": "orange"},
           {"head": "Serverless jobs", "body": "No cluster to start or size: compute is provided per task, billed per use.", "color": "purple"}],
 "steps": [
  {"say": "Cluster configuration, and the options. Ours is one fixed node, set by the cluster policy, and the utilization numbers say it's more than enough. Autoscaling gives a job cluster a minimum and a maximum number of workers: Databricks adds workers when tasks are waiting, and removes idle ones. It helps when the load varies a lot; for a small, steady job like ours it adds nothing.", "show": ["c1", "c2"]},
  {"say": "Against slow starts: pools keep a few idle machines ready, so clusters start in seconds, but you pay for the idle machines. And serverless jobs remove the cluster altogether. We haven't measured these in this chapter; they're documented options, and a good experiment for a real platform.", "show": ["c3", "c4"]},
 ]},
{"type": "table", "section": SP, "title": "Capacity planning: an estimate from measured numbers", "cols": ["Daily rows", "Executor time", "On 4 cores", "What to plan"], "widths": [2.6, 3.0, 2.6, 4.2],
 "rows": [["300,000 (today, measured)", "53 s", "≈ 1 min", "nothing: 23% busy"],
          ["3 million (10×)", "≈ 9 min", "≈ 2–3 min", "still one node; watch the merge"],
          ["30 million (100×)", "≈ 90 min", "≈ 25 min", "workers, or autoscaling; partitioned silver"],
          ["silver itself", "grows ≈ 220,000 claims a day", "", "the merge scans more every day"]],
 "steps": [
  {"say": "Capacity planning: will it still work with more data? This table is an estimate, simple arithmetic from today's measured metrics, assuming time grows with rows. It is not a test. At ten times today's volume, about nine minutes of executor time, two to three minutes on four cores: still one node.", "show": ["r1", "r2"]},
  {"say": "At a hundred times, about twenty five minutes on this node: time for workers, or autoscaling. And something the daily volume hides: silver grows by about two hundred and twenty thousand claims a day, so the merge has more to scan every day. That's the next thing to measure, and Chapter Thirty's performance work looks at it.", "show": ["r3", "r4"]},
 ]},
]
