from common import *

SC = "Cost"

SCENES = [
term(SC, "The bill, by service", "cost_services", [
  {"say": "Cost. Not estimates this time: Azure's Cost Management A P I, the same data as the invoice, for the course's resource group since the first of November. Azure Databricks: eight dollars and forty two cents. Storage, five cents. Usage appears in the bill eight to twenty four hours after it happens, so today's runs aren't in it yet.", "show": ["l1"]},
 ], label=AZLAB, width=118),
term(SC, "Databricks, by kind of DBU", "cost_meters", [
  {"say": "Databricks bills in DBUs, Databricks units, at a price that depends on the kind of compute. Our pipeline's job clusters: one point one seven DBUs, thirty five cents. That's thirty cents per DBU, the list price we've been using in estimates. Confirmed by the bill.", "show": ["l1"]},
  {"say": "And the surprise: the serverless SQL warehouse. Seven dollars fifty one, eighty nine percent of the whole Databricks bill. Not the pipeline: the warehouse we use to query results."},
 ], label=AZLAB, width=118),
term(SC, "By day", "cost_daily", [
  {"say": "By day: six dollars ninety four on the fifth of December alone. That's the day of Chapters Twenty Seven and Twenty Eight, with their many governance and deployment queries. Each query wakes the warehouse; it then stays up until it's been idle for its auto stop time.", "show": ["l1"]},
 ], label=AZLAB, width=118),
{"type": "compare", "section": SC, "title": "Why the warehouse cost more than the pipeline",
 "left": {"head": "Serverless SQL warehouse", "color": "orange", "items": ["billed per second while running", "including the idle minutes before auto-stop", "auto-stop was 5 minutes", "many short queries = many idle tails"]},
 "right": {"head": "Job clusters", "color": "blue", "items": ["start for a run, stop when it ends", "a few minutes per run", "cheap DBU rate for jobs", "plus the VM (billed separately)"]},
 "steps": [
  {"say": "Why? A serverless warehouse is billed per second while it runs, including the idle minutes before it stops itself. Ours stopped after five idle minutes. A query that takes two seconds can cost five minutes, and we ran hundreds of short queries.", "show": ["L"]},
  {"say": "Job clusters start for a run and stop when it ends, at a cheaper DBU rate. They also have a VM cost, which Azure bills separately, in the Databricks managed resource group.", "show": ["R"]},
 ]},
term(SC, "One setting, changed", "autostop", [
  {"say": "So one setting changed: the warehouse now stops after one idle minute instead of five. The first query after a pause waits a few seconds for it to start; every burst of queries costs up to four minutes less. Chapter Thirty's bill will show the effect.", "show": ["l1"]},
 ], label=RECLAB.replace("Azure Databricks · Runtime 18 LTS", "Databricks SQL warehouse settings"), width=118),
term(SC, "The VMs: not visible yet", "cost_managed", [
  {"say": "And the virtual machines. Their cost is in Databricks' managed resource group, which our identity can't read. The fix is a read only role, Cost Management Reader. The learner has been asked to grant it in the Azure portal. Until then, we estimate the VM part from list prices: about twenty two cents an hour for our node.", "show": ["l1"]},
 ], label=AZLAB, width=124),
{"type": "table", "section": SC, "title": "What a daily run costs (estimate from the run's times)", "cols": ["Part", "Calculation", "Cost"], "widths": [3.0, 6.4, 2.6],
 "rows": [["cluster time", "≈ 111 s start + 90 s load + 20 s monitor ≈ 3.7 min", ""],
          ["VM (list price)", "3.7 min × $0.226 / hour", "≈ $0.014"],
          ["DBUs (price confirmed by the bill)", "3.7 min × 1 DBU/hour × $0.30", "≈ $0.019"],
          ["one daily run", "", "≈ $0.03"]],
 "steps": [
  {"say": "What one daily run costs, from its measured times: about three point seven minutes of cluster time. One and a half cents for the VM, at list price, two cents for the DBUs, at the price the bill confirmed. About three cents a run. Half of it is the cluster starting.", "show": ["r1", "r2", "r3", "r4"]},
 ]},
term(SC, "Is anything running that shouldn't be?", "idle", [
  {"say": "The simplest cost check of all, and the first step of the cost runbook: is anything running that shouldn't be? Twenty five clusters, all terminated. The warehouse is running because this query woke it; it will stop one minute after the last query.", "show": ["l1"]},
 ], width=110),
]
