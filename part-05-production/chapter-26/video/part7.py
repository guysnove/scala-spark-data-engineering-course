import json
from common import *

SJ = "Azure SQL over JDBC"
def _bench():
    rows, rt = [], []
    for l in SH("bench").split("\n"):
        if not l.strip().startswith("{"): continue
        d = json.loads(l)
        if d["event"] == "round_trip": rt.append(d["median_ms"]); continue
        rows.append(d)
    return rows, rt

_rows, _rt = _bench()
def _brow(v):
    rs = [r for r in _rows if r["variant"] == v]
    return [v.replace("_", " "), str(rs[0]["batchsize"]), str(rs[0]["connections"]), " / ".join(f'{r["ms"]/1000:.1f} s' for r in rs), f'{max(r["rows_per_s"] for r in rs):,}']

SCENES = [
term(SJ, "Azure SQL Database on the free offer", "sqlinfo", [
  {"say": "Gold also goes to Azure SQL Database, for applications that need a relational database rather than a lakehouse. Our database is on Azure's free offer: serverless General Purpose, two vCores at most, and 'when free used up: auto pause', so it stops rather than bills. The firewall has exactly one rule, allow Azure services, which lets Databricks in Azure connect, and nothing from the internet.", "show": ["l1"]},
 ], width=110),
vs(SJ, "Publishing gold over JDBC, with a secret from the scope", {"s1": "c_tosql"}, [
  {"say": "The publisher. The JDBC U R L names the server and database, with encryption on. The user is a parameter; the password comes from the Spark configuration, which the job cluster fills from the Databricks secret scope. It never appears in code, job definitions or logs.", "show": ["s1", "b1"]},
  {"say": "The write: gold, in four partitions, so four connections in parallel, twenty thousand rows per batch, and the SQL Server driver's bulk copy. Mode overwrite with truncate, so the table and its permissions survive and only the rows are replaced. Those settings came from a measurement, which we'll see in a moment.", "show": ["b2"]},
  {"say": "Then it reads the table back and reconciles: same row count, same total paid, to the cent, or the task fails.", "show": ["b3"]},
 ], {"b1": ("ts_secret", "password from the secret scope"), "b2": ("ts_write", "measured settings"), "b3": ("ts_recon", "reconcile, or fail")}),
{"type": "table", "section": SJ, "title": "The first publishes were slow", "cols": ["Run", "Rows", "Write time", "Rows per second", "Settings"], "widths": [2.6, 1.6, 1.8, 2.2, 4.4],
 "rows": [["run 1 (1 Dec 13:35)", "52,370", "260.9 s", "201", "2 connections, 5,000-row batches, no bulk copy"],
          ["run 2 (13:56)", "68,370", "226.1 s", "302", "bulk copy on, 5,000-row batches, 2 connections"],
          ["dev run 3 (14:34)", "68,370", "7.3 s", "9,303", "bulk copy, 20,000-row batches, 4 connections"]],
 "steps": [
  {"say": "The first publish to Azure SQL, with two connections and five thousand row batches, took two hundred sixty one seconds for fifty two thousand rows: two hundred rows a second. Turning on the driver's bulk copy barely helped: two hundred twenty six seconds. The database was not the problem: its own metrics showed under two per cent CPU and one per cent log writes during the load.", "show": ["r1", "r2"]},
  {"say": "The final version did the same sixty eight thousand rows in seven point three seconds. What changed? We stopped guessing, and measured.", "show": ["r3"]},
 ]},
{"type": "table", "section": SJ, "title": "Measured: one factor at a time (two benchmark runs)", "cols": ["Variant", "Batch", "Connections", "Time (run 1 / run 2)", "Best rows/s"], "widths": [3.0, 1.4, 1.8, 3.2, 2.0],
 "rows": [_brow(v) for v in ("defaults", "defaults_x4", "bulk_5000_x1", "bulk_20000_x1", "bulk_20000_x4")],
 "steps": [
  {"say": "A small benchmark job, SqlBench, wrote the same gold table to scratch tables in five ways, and counted the rows back each time. First, the network: twenty tiny queries from the cluster to the database took a median of thirty five to thirty nine milliseconds each, because the database is in Central US and the cluster in East US Two. Spark's defaults: one connection, batches of a thousand: about a hundred ninety five seconds, both times.", "show": ["r1"]},
  {"say": "Four connections, same batches: ninety seconds, roughly twice as fast. Bulk copy with one connection: with five thousand row batches, two hundred thirty to two hundred forty seconds, worse than the defaults; with twenty thousand, a hundred thirty eight.", "show": ["r2", "r3", "r4"]},
  {"say": "Bulk copy with twenty thousand row batches and four connections: three to four seconds. Fifty times faster. And the order of the runs didn't matter: in the second run it went first, and was still fast.", "show": ["r5"]},
 ]},
{"type": "statement", "section": SJ, "title": "What we know, and what we don't",
 "text": "We measured a 50× difference between settings. We did not prove why bulk copy only pays off with several connections.",
 "sub": "Round trips explain some of the slow cases, not all: 69 batches × 39 ms is under 3 s, not 195 s. The honest conclusion is the measurement and the setting it selected; the mechanism is left as an exercise in the materials, with the benchmark code to test your own idea.",
 "steps": [
  {"say": "An honest note. We measured a fifty times difference between settings. We did not prove why bulk copy only pays off together with several connections. Network round trips explain part of it, but not all: sixty nine batches at thirty nine milliseconds is under three seconds, not a hundred ninety five.", "show": ["s"]},
  {"say": "So the conclusion we can defend is the measurement, and the setting it selected. The mechanism is an open question, left as an exercise, with the benchmark code so you can test your own explanation. That's how performance work should read: what was measured, what was chosen, and what is still a guess.", "show": ["sub"]},
 ]},
term(SJ, "The final publish, reconciled", "dev_sql", [
  {"say": "The last dev run's publish: sixty eight thousand three hundred seventy rows in gold, the same in Azure SQL; four hundred sixty three million, seven hundred ninety nine thousand, nine hundred thirty six dollars and forty six cents paid on both sides; written in seven point three seconds, with bulk copy.", "show": ["l1"]},
 ], width=120),
{"type": "statement", "section": SJ, "title": "Azure Synapse Analytics: documented only",
 "text": "Synapse was not created for this course. A SQL warehouse on Databricks served our queries, and Azure SQL our applications.",
 "sub": "Serverless SQL pools (pay per TB scanned) query files in ADLS directly; dedicated SQL pools are provisioned and billed per hour. From Spark, the same JDBC ideas as Azure SQL. Not run here: more resources and permissions, no new Scala skills.",
 "steps": [
  {"say": "One more Azure service you'll meet: Azure Synapse Analytics. We documented it, and did not create it. It offers serverless SQL pools, which charge per terabyte scanned and can query Delta and Parquet files in the lake directly, and dedicated SQL pools, provisioned and billed per hour.", "show": ["s"]},
  {"say": "From Spark, you'd connect with the same JDBC ideas you just saw for Azure SQL. We left it out because it adds another workspace, storage account and permissions without teaching a new Scala skill, and our budget is better spent on the real pipeline. In this course, documented only.", "show": ["sub"]},
 ]},
]
