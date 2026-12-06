from common import *

SW = "Welcome"; SO = "Observability"

SCENES = [
{"type": "title", "section": SW, "title": "Chapter 29", "text": "Data Observability, Reliability, Cost, and Production Operations",
 "sub": "Monitoring the claims platform: structured logs, Spark metrics, SLOs as code, a monitor that judges the data, two real incidents (detected, diagnosed, recovered), runbooks, and what it all costs, from Azure's bill.",
 "steps": [
  {"say": "Welcome to Chapter Twenty Nine: data observability, reliability, cost, and production operations. In the last chapter, our claims pipeline learned to deploy itself. Now it has to run every day, and someone has to know whether it worked. Not just whether the job finished, but whether the data is right. In this chapter we add monitoring to the pipeline, and then we break it on purpose, twice, for real, in the dev environment: we detect each problem, find its cause, and recover. Everything you'll see ran on the sixth of December, including two mistakes we didn't plan. As always, the data is synthetic."},
 ]},
{"type": "bullets", "section": SW, "title": "By the end of this chapter, you can…", "numbered": True,
 "items": ["Explain data observability, and why a green job can still be wrong", "Write structured logs and keep Spark execution metrics",
           "Define SLOs as code, and test them", "Monitor a pipeline: checks, alerts, a dashboard, lineage",
           "Detect, diagnose and recover from an incident", "Use retries, repairs and reprocessing safely",
           "Read performance, utilization and capacity from real metrics", "Read the real cost from the bill, and reduce it"],
 "steps": [
  {"say": "The plan. What observability means for data, and why a job that succeeds can still deliver wrong data. Structured logs, and Spark's execution metrics, kept as tables.", "show": ["i1", "i2"]},
  {"say": "Service level objectives, written as code and tested. A monitor task that judges every day's data, with alerts, a dashboard, and lineage.", "show": ["i3", "i4"]},
  {"say": "Then two incidents: detection, diagnosis, recovery, and what retries and repairs really do. Performance and capacity, from measured numbers. And the cost, read from Azure's bill, where we'll find a surprise.", "show": ["i5", "i6", "i7", "i8"]},
 ]},
{"type": "compare", "section": SO, "title": "Monitoring the job is not monitoring the data",
 "left": {"head": "What the job tells you", "color": "blue", "items": ["it ran, and finished", "it succeeded or failed", "how long it took", "the error, if there was one"]},
 "right": {"head": "What the data's users need", "color": "orange", "items": ["is today's data there? (freshness)", "is all of it there? (volume)", "are the values sensible? (quality)", "where did each row come from? (lineage)"]},
 "steps": [
  {"say": "Here's the idea behind this whole chapter. A job can tell you that it ran, that it succeeded, how long it took, and the error if it failed. That's monitoring the job.", "show": ["L"]},
  {"say": "But the people who use the data ask different questions. Is today's data there? Is all of it there? Are the values sensible? And where did each row come from? A job can succeed and still get every one of those wrong. Data observability means being able to answer them, from the outside, at any moment.", "show": ["R"]},
 ]},
{"type": "cards", "section": SO, "title": "Five signals for data", "cols": 3,
 "cards": [{"head": "Freshness", "body": "Was the day loaded on time?", "color": "blue"},
           {"head": "Volume", "body": "About as many rows as usual?", "color": "green"},
           {"head": "Distribution", "body": "Do the values look like the usual values?", "color": "orange"},
           {"head": "Schema", "body": "Same columns and types as agreed?", "color": "purple"},
           {"head": "Lineage", "body": "Which file, and which run, produced this row?", "color": "gray"}],
 "steps": [
  {"say": "Five signals cover most data problems. Freshness: was the day loaded, and on time? Volume: about as many rows as usual? A file cut in half shows up here.", "show": ["c1", "c2"]},
  {"say": "Distribution: do the values look like the usual values? An average that jumps a hundredfold is a signal. Schema: are the columns and types the ones agreed? Our contracts from Chapter Twenty Five already check that. And lineage: for any row, which file and which run produced it. We'll use all five today.", "show": ["c3", "c4", "c5"]},
 ]},
{"type": "flow", "section": SO, "title": "What we add to the pipeline", "grid": [5, 1], "box_w": 250, "box_h": 150,
 "nodes": [{"id": "l", "label": "load", "sub": "structured logs + Spark metrics", "pos": [0, 0], "color": "blue"},
           {"id": "m", "label": "monitor", "sub": "7 checks against SLOs", "pos": [1, 0], "color": "green"},
           {"id": "h", "label": "ops tables", "sub": "health · alerts · stage_metrics", "pos": [2, 0], "color": "orange"},
           {"id": "d", "label": "dashboard", "sub": "a person sees the state", "pos": [3, 0], "color": "purple"},
           {"id": "r", "label": "runbook", "sub": "what to do about it", "pos": [4, 0], "color": "gray"}],
 "edges": [["l", "m", ""], ["m", "h", ""], ["h", "d", ""], ["d", "r", ""]],
 "steps": [
  {"say": "What we'll build, in one picture. The load task now writes structured logs, and keeps Spark's execution metrics for every stage. After it, a new monitor task runs seven checks on the data, against objectives written in code.", "show": ["l", "m", "e1"]},
  {"say": "The results go to tables: every check into a health table, failures into an alerts table, and a critical failure fails the run. A dashboard shows the state at a glance. And for every alert, a runbook says what to do. Version one point four point zero of the platform; and, after the first incident, one point four point one.", "show": ["h", "d", "r", "e2", "e3", "e4"]},
 ]},
]
