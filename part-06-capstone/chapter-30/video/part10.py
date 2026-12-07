from common import *

SC = "Cost and capacity"

SCENES = [
term(SC, "The whole bill, since 1 November", "cost_sub", [
  {"say": "What the whole course has cost so far, from Azure's bill, for the entire subscription, now that the cost reader role was granted. Fourteen dollars eighty eight. Azure Databricks: thirteen forty two, most of it the SQL warehouse, as Chapter Twenty Nine found. The virtual machines that ran every job of every chapter: eighty eight cents. Storage, forty two cents.", "show": ["l1"]},
  {"say": "Against a hundred dollar cap, and two hundred dollars of free credit. Usage reaches the bill eight to twenty four hours late, so today's last runs will add a little more."},
 ], label=AZLAB, width=118),
term(SC, "By day", "cost_daily", [
  {"say": "By day. The fifth of December, the governance and deployment chapters with their many queries: six ninety four. The sixth, so far: five dollars, for Chapters Twenty Nine and Thirty together, with the warehouse now stopping after one idle minute instead of five.", "show": ["l1"]},
 ], label=AZLAB, width=118),
term(SC, "Capacity: four cores", "quota", [
  {"say": "And the capacity limit we hit today: four virtual CPUs in the region, for the whole subscription. Our job cluster uses four. So one cluster at a time, for CI, for the daily job, for everything. A real platform asks Azure for more quota before it's needed, the same way it plans storage and money; here, the course simply runs one job at a time.", "show": ["l1"]},
 ], width=110),
{"type": "table", "section": SC, "title": "What a day costs, and what scale would cost", "cols": ["", "Today (measured)", "At 10× the data (estimate)"], "widths": [3.6, 4.4, 4.4],
 "rows": [["daily run, cluster time", "≈ 5 min (2 start, 3 work)", "≈ 8–10 min, still one node"],
          ["daily run, VM + DBUs", "≈ $0.04", "≈ $0.07"],
          ["a month of daily runs", "≈ $1.20", "≈ $2.10"],
          ["full reprocessing", "≈ 5.5 min, ≈ $0.04", "≈ 30 min; more cores (quota)"],
          ["the query warehouse", "the largest cost so far", "auto-stop 1 min; query less often"]],
 "steps": [
  {"say": "What a day costs. Measured: a daily run is about five minutes of cluster time, two of them starting the cluster, about four cents. A month of daily runs: about a dollar twenty.", "show": ["r1", "r2", "r3"]},
  {"say": "At ten times the data, an estimate from the stage metrics: still one node, about seven cents a run. Full reprocessing grows with history, so at scale it needs more cores, which means more quota first. And the biggest cost lever is still the query warehouse, not the pipeline.", "show": ["r4", "r5"]},
 ]},
]
