import json, os
from common import *

SQ = "Delta tables, SQL warehouse and notebooks"
NB = json.load(open(os.path.join(HERE, "..", "recorded", "explore_notebook_prod.json")))
def _nb(i): r = [c["results"] for c in NB if c["results"] and c["results"].get("type") == "table"][i]; return [x["name"] for x in r["schema"]], r["data"]

SCENES = [
term(SQ, "Every table, in both environments", "tables", [
  {"say": "The tables the jobs created, listed through Unity Catalog's information schema, queried on the serverless SQL warehouse. The same six tables in claims dev and claims prod: bronze claims raw, silver claims and its quarantine, gold member month, and two operational tables, the environment probe and the run log. All Delta.", "show": ["l1"]},
 ], width=110),
term(SQ, "Where a managed table really lives", "detail", [
  {"say": "Describe detail on prod silver claims. Format: delta. Location: in our own storage account, in the lake container, under claims prod: because the catalog's storage root points there. Unity Catalog adds its own folder structure with I Ds, so nobody should read these files directly; you go through the table name, and its permissions.", "show": ["l1"]},
  {"say": "One file of about six and a half megabytes for seven hundred forty two thousand claims. And reader version three, writer version seven: Delta protocol versions, which decide which engines can read and write the table. Chapter Twenty Seven comes back to that."},
 ], width=110),
term(SQ, "The table's history: four MERGEs and an OPTIMIZE we didn't run", "history", [
  {"say": "Describe history on the same table. Version zero: created. Then a MERGE per day: two hundred ninety six thousand inserted on day one; on days two and three, about two hundred twenty thousand inserted and fifty thousand updated: new versions of earlier claims.", "show": ["l1"]},
  {"say": "Version four is an OPTIMIZE we never wrote: Databricks compacted the small files by itself, which is called predictive optimization. And version five, the re run of day three: a MERGE that inserted zero rows and updated zero. Idempotence, recorded by Delta itself."},
 ], width=100),
term(SQ, "Dev and prod: same code, same input, same answer", "compare", [
  {"say": "One query across both catalogs: seven hundred forty two thousand two hundred ninety rows and the same total amount, to the cent, in dev and in prod. Same JAR, same input files, different catalogs, identical results. That's the property you want before you trust a deployment.", "show": ["l1"]},
 ], width=100),
term(SQ, "The run log, read with SQL", "runlog", [
  {"say": "And prod's run log, read with SQL: one row per day, with the job run id in each run id, so any number here leads back to the exact job run, and its logs.", "show": ["l1"]},
 ], width=110),
term(SQ, "The SQL warehouse, and how BI tools connect", "whinfo", [
  {"say": "The warehouse itself: the serverless starter warehouse, which we shrank to two X small, four D B Us an hour, with auto stop after five minutes. Its JDBC U R L and H T T P path are what a B I tool such as Power BI, or a Scala program, uses to connect, signing in with an Entra I D token or a personal access token. Every query in this chapter ran here, and started it within about fifteen seconds.", "show": ["l1"]},
 ], width=110),
vs(SQ, "A notebook for exploring", {"s1": "c_notebook"}, [
  {"say": "Notebooks. This one is a Scala notebook, saved as a plain source file in the project, and imported to the workspace by the deploy script. A widget makes the catalog a parameter, so the same notebook explores dev or prod.", "show": ["s1", "b1"]},
  {"say": "And display: Databricks' table and chart view of a query. It runs as the last task of each job, on the same cluster.", "show": ["b2"]},
 ], {"b1": ("nb_widget", "catalog as a widget"), "b2": ("nb_display", "display()")}),
{"type": "table", "section": SQ, "title": "The notebook's results, from the prod run", "cols": _nb(0)[0], "widths": [2.2, 1.6, 1.6, 1.9, 1.8, 1.6, 1.4],
 "rows": [[str(x) for x in r] for r in _nb(0)[1]],
 "steps": [
  {"say": "Its first result, exported from the prod job run: the run log, day by day, in seconds. Thirty to forty seconds per day of three hundred thousand rows, on one four core machine.", "show": ["r1", "r2", "r3", "r4"]},
 ]},
{"type": "table", "section": SQ, "title": "…and why rows were quarantined, and what was paid", "cols": ["issue", "rows", "", "month", "claims", "paid ($)"], "widths": [3.0, 1.6, 0.4, 1.8, 1.8, 3.0],
 "rows": [[a[0], f"{a[1]:,}", "", b[0], f"{b[1]:,}", f"{float(b[2]):,.2f}"] for a, b in zip(_nb(1)[1], _nb(2)[1] + [["", 0, 0]])][:4] +
         [[_nb(1)[1][4][0], f"{_nb(1)[1][4][1]:,}", "", "", "", ""]],
 "steps": [
  {"say": "Its other two results. On the left, quarantine reasons across all three days: eight thousand eight hundred sixty eight broken rules, spread over the five kinds we planted.", "show": ["r1", "r2", "r3", "r4", "r5"]},
  {"say": "On the right, claims and paid amount per service month. The months add up to four hundred sixty three million, seven hundred ninety nine thousand, nine hundred thirty six dollars and forty six cents, exactly what we'll find in Azure SQL in a moment."},
 ]},
{"type": "compare", "section": SQ, "title": "Notebook or compiled JAR?",
 "left": {"head": "Notebook", "color": "blue", "items": ["explore data, prototype, explain results", "interactive: run a cell, look, change it", "hard to unit-test, review and version well", "ours: reads the tables, writes nothing"]},
 "right": {"head": "Compiled JAR (our pipeline)", "color": "green", "items": ["production logic that must not break", "compiled: type errors found before deploy", "unit-tested, reviewed, versioned (1.0.4)", "the same artifact in dev and prod"]},
 "steps": [
  {"say": "So, notebook or compiled JAR? Notebooks are excellent for exploring data, prototyping, and explaining results: run a cell, look, change it. But they're hard to unit test, review line by line, and version.", "show": ["L"]},
  {"say": "Production logic belongs in compiled, tested code: the compiler finds type errors before deployment, the tests from Chapter Twenty Five run against the cluster's Spark, and the same versioned artifact goes to dev and prod. Many teams use both, as we did: the JAR writes the tables; the notebook only reads them.", "show": ["R"]},
 ]},
]
