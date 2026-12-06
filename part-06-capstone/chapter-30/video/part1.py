from common import *

SW = "Welcome"; SA = "The platform"

SCENES = [
{"type": "title", "section": SW, "title": "Chapter 30", "text": "Build an Enterprise Healthcare Claims Processing and Analytics Platform",
 "sub": "The capstone: every chapter's work in one platform on Azure Databricks. Four kinds of input, file tracking, history, gold reports, tests, CI/CD, governance and monitoring, and ten tests it must pass, run for real.",
 "steps": [
  {"say": "Welcome to Chapter Thirty, the capstone of the course. Since Chapter Twenty Five we've built a claims pipeline one piece at a time: tests, the cloud, governance, automated deployment, monitoring. Now we bring it all together into one platform, version two point zero, and put it through ten tests, from a simple new file to a production release. Everything ran for real on the sixth of December, including two failures we did not plan, which you'll see us diagnose and fix. And as always, the data is synthetic: no real patients, no real claims."},
 ]},
{"type": "bullets", "section": SW, "title": "By the end of this chapter, you can…", "numbered": True,
 "items": ["Design a platform from sources to reports, and explain every layer", "Build a configurable ingestion framework with file tracking",
           "Detect duplicate files, invalid files and invalid records", "Keep history: every claim version, and plan changes (SCD type 2)",
           "Build gold reports, including a point-in-time join", "Recover from failures: repair, retry, full reprocessing",
           "Find and fix slow Spark operations, with measurements", "Release to production through CI/CD, with approval"],
 "steps": [
  {"say": "What you'll be able to do. Design a platform from its sources to its reports, and explain why each layer exists. Build an ingestion framework driven by configuration, which tracks every file that arrives.", "show": ["i1", "i2"]},
  {"say": "Detect duplicate files, broken files and invalid records. Keep history: every version of every claim, and members' plan changes over time. Build reports that use the right history for each date.", "show": ["i3", "i4", "i5"]},
  {"say": "And run it like a production system: recover from failures, rebuild everything on request, measure and fix slow operations, and release to production through the CI/CD pipeline, with a person's approval.", "show": ["i6", "i7", "i8"]},
 ]},
{"type": "flow", "section": SA, "title": "The platform, end to end", "grid": [6, 2], "box_w": 220, "box_h": 140,
 "nodes": [{"id": "c", "label": "clearinghouse", "sub": "CSV, CSV.gz", "pos": [0, 0], "color": "gray"},
           {"id": "p", "label": "provider portal", "sub": "JSON lines", "pos": [0, 1], "color": "gray"},
           {"id": "i", "label": "ingest", "sub": "fingerprint, validate, decide", "pos": [1, 0], "color": "blue"},
           {"id": "e", "label": "enrollment", "sub": "Azure SQL, JDBC", "pos": [1, 1], "color": "gray"},
           {"id": "b", "label": "bronze", "sub": "raw, with lineage", "pos": [2, 0], "color": "orange"},
           {"id": "s", "label": "silver", "sub": "valid, latest, history", "pos": [3, 0], "color": "green"},
           {"id": "m", "label": "member plans", "sub": "SCD type 2", "pos": [3, 1], "color": "green"},
           {"id": "g", "label": "gold", "sub": "member, plan, ops", "pos": [4, 0], "color": "purple"},
           {"id": "o", "label": "monitor", "sub": "7 checks", "pos": [5, 0], "color": "blue"}],
 "edges": [["c", "i", ""], ["p", "i", ""], ["i", "b", ""], ["b", "s", ""], ["e", "m", ""], ["s", "g", ""], ["m", "g", ""], ["g", "o", ""]],
 "steps": [
  {"say": "The whole platform on one screen. Claims arrive from two senders: a clearinghouse, sending CSV files, sometimes compressed, and a provider portal, sending JSON. The ingest step fingerprints each file, validates it, and decides whether to load it.", "show": ["c", "p", "i", "e1", "e2"]},
  {"say": "Bronze keeps every row exactly as received, with where it came from. Silver keeps valid claims, their latest version, and every version in a history table. And a third source, an enrollment system in an Azure SQL database, feeds members' plans, kept with their history.", "show": ["b", "s", "e", "m", "e3", "e4", "e5"]},
  {"say": "Gold builds the reports, and the monitor from Chapter Twenty Nine judges every day. One Databricks job runs all of it, one day per run.", "show": ["g", "o", "e6", "e7", "e8"]},
 ]},
{"type": "table", "section": SA, "title": "The ten tests, and where each ran", "cols": ["#", "Test", "How it ran"], "widths": [0.8, 4.4, 7.2],
 "rows": [["1", "a new input file", "day 6: a CSV.gz and a JSON file, in dev"],
          ["2", "an invalid record", "C90000001, a negative amount, in the JSON file"],
          ["3", "a duplicate file", "day 6 re-sent under another name"],
          ["4", "an updated transaction", "C00000123, version 9 of a claim from day 1"],
          ["5", "a late-arriving record", "C90000002: care on 15 August, sent on 6 November"],
          ["6", "a failed job", "two real, unplanned failures, then a cut-off file on day 7"],
          ["7", "a retry", "task retries, and run repairs with the right day"],
          ["8", "a full reprocessing request", "the reprocessing job: everything rebuilt from bronze"],
          ["9", "a slow Spark operation", "measured locally on 1.5 million rows, then fixed"],
          ["10", "a deployment to a separate environment", "release v2.0.1 to production, with approval"]],
 "steps": [
  {"say": "The ten tests the platform must pass. Five are about data: a new file, an invalid record, a duplicate file, an update to a claim, and a record that arrives late. For each, we planted a marked claim, so we can follow it through every table.", "show": ["r1", "r2", "r3", "r4", "r5"]},
  {"say": "Five are about operations: a failed job, a retry, a full reprocessing request, a slow Spark operation, and a deployment to a separate environment. The failed job happened three times; twice by accident. That's what makes it a real test.", "show": ["r6", "r7", "r8", "r9", "r10"]},
 ]},
]
