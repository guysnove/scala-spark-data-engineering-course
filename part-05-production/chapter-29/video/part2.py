from common import *

SL = "Logs and metrics"

SCENES = [
{"type": "cards", "section": SL, "title": "Logs, metrics, traces", "cols": 3,
 "cards": [{"head": "Logs", "body": "Events: what happened, when, with details. Searchable.", "color": "blue"},
           {"head": "Metrics", "body": "Numbers over time: rows, seconds, bytes. Comparable.", "color": "green"},
           {"head": "Traces", "body": "One request through many systems. Less useful for batch jobs.", "color": "gray"}],
 "steps": [
  {"say": "Three kinds of telemetry. Logs are events: what happened, when, with details; you search them. Metrics are numbers measured over time: rows, seconds, bytes; you compare them and draw them.", "show": ["c1", "c2"]},
  {"say": "Traces follow one request through many services. They matter for web systems; for a batch pipeline like ours, logs and metrics do the work.", "show": ["c3"]},
 ]},
vs(SL, "Structured logging: one JSON object per event", {"s1": "c_log"}, [
  {"say": "Our log helper, from Chapter Twenty Six. It already printed one JSON object per event, rather than a sentence. Now every line starts with three more fields.", "show": ["s1", "b1"]},
  {"say": "A UTC timestamp, a level such as INFO or ERROR, and the component: pipeline or monitor. Why does it matter? Because a program can filter and sort these lines without guessing at free text: show me every error from the monitor yesterday, in order.", "show": ["b2"]},
 ], {"b1": ("lg_why", "one JSON object per event"), "b2": ("lg_line", "ts · level · component")}),
term(SL, "The log, as Databricks delivered it", "driverlog", [
  {"say": "And here's the real thing: the driver's output from day three of the deployment run, delivered by Databricks to the log volume. The start event, with the catalog, the day and the input. Then one line per pipeline step, with its Spark metrics. Notice that Databricks itself hid part of the storage address, as if it were a credential: a reminder that logs are read by many people, so never log secrets.", "show": ["l1"]},
 ], width=124),
vs(SL, "Spark execution metrics, kept", {"s1": "c_listener"}, [
  {"say": "Spark measures everything it does: every task's run time, CPU time, garbage collection, bytes read, shuffled and spilled. The Spark UI shows them, then forgets them when the cluster stops. So we keep them. This is a Spark listener: a Scala class that Spark calls on events.", "show": ["s1"]},
  {"say": "When a stage starts, we note which pipeline step caused it: the step's name travels as the job description.", "show": ["b1"]},
  {"say": "When it completes, we keep one row with its metrics. Eighteen numbers per stage, collected while the job runs, at almost no cost.", "show": ["b2"]},
 ], {"b1": ("sm_sub", "which step?"), "b2": ("sm_done", "one row per stage")}),
vs(SL, "Wiring it into the pipeline", {"s1": "c_metrics"}, [
  {"say": "In the pipeline, the listener is registered before the work starts, and its rows are appended to a table, ops dot stage metrics, with the run id and the day.", "show": ["s1", "b1", "b2"]},
  {"say": "And if the load fails, it logs an ERROR event with the error's class and message, still keeps the metrics, then fails as before. A failed run is exactly when you want the most information.", "show": ["b3"]},
 ], {"b1": ("cp_reg", "register"), "b2": ("cp_keep", "keep as a table"), "b3": ("cp_fail", "even on failure")}),
term(SL, "Where the time went: day 3", "phases3", [
  {"say": "The result, queried from that table: day three of the deployment run, per pipeline step. Forty one stages in total. Quarantine and the merge took the most executor time, about seven and six seconds; the merge into silver also wrote the most shuffle data, thirty two megabytes. And no spill at all: nothing ran out of memory.", "show": ["l1"]},
 ], label=SQLLAB, width=124),
term(SL, "One step, stage by stage", "stages_raw", [
  {"say": "One step in detail: the merge. Each stage, with its tasks, wall clock time, executor time, CPU time, garbage collection, and the shuffle it read and wrote. Look at the shuffle columns: the nine point eight megabytes stage one six three wrote are exactly what stage one six five read. That's a shuffle: one stage writes its output in pieces, the next reads them. When a step gets slower one day, this is where you look first: which stage changed, and in which number.", "show": ["l1"]},
 ], label=SQLLAB, width=124),
]
