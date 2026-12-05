from common import *

SX = "Exercises"; SS = "Summary"

SCENES = [
{"type": "cards", "section": SX, "title": "Guided exercises", "cols": 2,
 "cards": [{"head": "Guided 1 · Costs and access (done together)", "body": "Price every resource first; storage with a managed identity and RBAC on one account; no keys.", "color": "blue"},
           {"head": "Guided 2 · Unity Catalog and environments (done together)", "body": "Credential, locations, a catalog per environment; same JAR, different parameters.", "color": "green"},
           {"head": "Guided 3 · Build and deploy (done together)", "body": "Match the runtime, provided Spark, a thin versioned JAR, a multi-task job on a job cluster.", "color": "orange"},
           {"head": "Guided 4 · Query, publish, measure (done together)", "body": "Delta history on the SQL warehouse, JDBC to Azure SQL, timings and a cost estimate from real runs.", "color": "purple"}],
 "steps": [
  {"say": "Time to practise. Four guided exercises, done together in this chapter: costs and secure access; Unity Catalog and environments; building and deploying the JAR; and querying, publishing and measuring. The steps are in the exercises file; every command is there, with what we got when we ran it.", "show": ["c1", "c2", "c3", "c4"]},
 ]},
{"type": "cards", "section": SX, "title": "Independent exercises", "cols": 3,
 "cards": [{"head": "A · A quality gate", "body": "Fail a day with over 2% quarantined. A pure function, unit-tested on runs 1 and 2.", "color": "blue"},
           {"head": "B · SQL on the warehouse", "body": "Top 5 members by paid; dev and prod row counts, table by table.", "color": "green"},
           {"head": "C · What would it cost daily?", "body": "From the real run records: per run, and per month of daily runs.", "color": "orange"}],
 "steps": [
  {"say": "Three independent exercises. A: a quality gate: the job should fail, not succeed, when more than two per cent of a day is quarantined. Write it as a pure function with unit tests, and check it against the real counts of runs one and two.", "show": ["c1"]},
  {"say": "B: two queries on the SQL warehouse. And C: from the real run records, what would this pipeline cost to run every day for a month? Pause here and try them. The solutions follow.", "show": ["c2", "c3"]},
 ]},
term(SX, "Solution A: the gate, tested on real counts", "sol_a", [
  {"say": "Solution A. The gate is a small pure function: share quarantined, compared with a limit, with impossible counts refused. Four tests pass: run two's day one, under one per cent, passes; run one's day one, thirty two point seven six per cent, our generator bug, fails. Wired into the pipeline right after the reconciliation, run one would have stopped red instead of finishing green.", "show": ["l1"]},
 ], label=LOCLAB, width=110),
term(SX, "Solution B1: top members by paid, in prod", "sol_b1", [
  {"say": "Solution B, first query: the five members with the most paid, across all months, straight from the gold table in prod.", "show": ["l1"]},
 ], width=110),
term(SX, "Solution B2: dev and prod, table by table", "sol_b2", [
  {"say": "And the second: row counts per table in both environments. Bronze, silver, quarantine and gold all match between dev and prod.", "show": ["l1"]},
 ], width=110),
term(SX, "Solution C: what a daily run would cost", "sol_c", [
  {"say": "Solution C, computed from the six real run records and list prices. Each run cost between five and sixteen cents. A production run that processes one day of input, paying the cluster start every time, takes about three minutes: about three cents. Every day for a month: under a dollar, plus storage and any warehouse queries. An estimate, as the script says: Azure's cost report is the authority.", "show": ["l1"]},
 ], label=LOCLAB, width=110),
qz(1, "Why does our cloud build mark Spark as 'provided'?", ["to make it compile faster", "the cluster supplies Spark; packaging ours would put two Sparks on the class path", "Databricks forbids Spark JARs", "it's only needed for tests"], 1,
   "Compile against it; don't ship it.", "Question one. Why does the cloud build mark Spark as provided?", "B: the cluster supplies its own Spark; we compile against the same version and don't package it.", total=8),
qz(2, "The cluster runs Spark 4.1.0; the course used 4.2.1 locally. What do we compile against?", ["4.2.1, the newest", "4.1.0, the cluster's version", "either: Spark is backwards compatible", "the version in Maven Central's latest tag"], 1,
   "The runtime decides.", "Question two. Locally we used Spark four point two point one; the cluster runs four point one point zero. What do we compile against?", "B: the cluster's version. A JAR built against a newer Spark can call methods the cluster doesn't have.", total=8),
qz(3, "How does Databricks reach our ADLS Gen2 data, with no keys?", ["an account key in the job definition", "a SAS token in the notebook", "a managed identity, via a Unity Catalog storage credential", "public blob access"], 2,
   "Identities, not keys.", "Question three. How does Databricks reach our data lake without any storage key?", "C: a managed identity on an access connector, wrapped by a Unity Catalog storage credential, with a role on one storage account.", total=8),
qz(4, "What separates dev from prod in our deployment?", ["different code branches", "the catalog (and its storage folder) passed as a parameter; the same JAR", "different Spark versions", "nothing"], 1,
   "Same artifact, different configuration.", "Question four. What separates dev from prod in our deployment?", "B: parameters: the catalog, its storage folder, the volume and the job. The JAR is the same build.", total=8),
qz(5, "Run 1 finished green but quarantined a third of the data. The cause?", ["a Spark bug", "the data generator gave service dates after the file day", "Unity Catalog permissions", "the SQL warehouse"], 1,
   "Green isn't right.", "Question five. Our first run finished green, but quarantined a third of the rows. What was the cause?", "B: our own generator gave claims service dates in the future of the file day; the pipeline was right to refuse them.", total=8),
qz(6, "Which change made the JDBC publish about 50× faster?", ["a bigger cluster", "bulk copy with 20,000-row batches over 4 connections", "turning off encryption", "moving the database to East US 2"], 1,
   "Measured, one factor at a time.", "Question six. Which change made the publish to Azure SQL about fifty times faster?", "B: bulk copy, with twenty thousand row batches, over four parallel connections, as measured by the benchmark.", total=8),
qz(7, "Why did we delete and recreate the first workspace?", ["it was in the wrong region", "it had an always-on NAT gateway (~$33/month) that can't be removed later", "Unity Catalog wasn't enabled", "the free trial tier expired"], 1,
   "Price idle costs too.", "Question seven. Why did we delete and recreate our first Databricks workspace?", "B: it came with a NAT gateway billed every hour, about thirty three dollars a month, and that setting can't be changed after creation.", total=8),
qz(8, "Version 5 of silver's history is a MERGE with 0 inserted, 0 updated. What does it show?", ["a failed job", "the re-run of day 3 changed nothing: the load is idempotent", "Delta lost data", "the OPTIMIZE removed rows"], 1,
   "Idempotence, recorded by Delta.", "Question eight. In silver's history, version five is a MERGE that inserted zero rows and updated zero. What does that show?", "B: the re run of day three changed nothing. Running a day twice is safe.", total=8),
{"type": "bullets", "section": SS, "title": "Summary", "numbered": False,
 "items": ["Price every resource, including what it costs idle, before creating it",
           "One resource group, tagged; a deploy identity limited to it",
           "Storage through a managed identity and RBAC on one account: no keys",
           "Unity Catalog: credential → locations → a catalog per environment",
           "Compile against the cluster's runtime; Spark provided; thin, versioned JAR",
           "Job clusters for pipelines; one JAR, parameters per environment",
           "Query Delta on a SQL warehouse; publish over JDBC and reconcile",
           "Measure performance and cost from real runs; label what's estimated"],
 "steps": [
  {"say": "To sum up. Price every resource before you create it, including what it costs while idle. Keep everything in one tagged resource group, with a deployment identity limited to it.", "show": ["i1", "i2"]},
  {"say": "Reach storage through a managed identity and a role on one account: no keys. Govern data with Unity Catalog: a credential, external locations, and a catalog per environment.", "show": ["i3", "i4"]},
  {"say": "Compile against the cluster's runtime, with Spark provided, into a thin, versioned JAR. Run pipelines on job clusters, with one JAR and parameters per environment.", "show": ["i5", "i6"]},
  {"say": "Query Delta tables on a SQL warehouse, publish over JDBC, and reconcile. And measure performance and cost from real runs, saying clearly what's measured and what's estimated.", "show": ["i7", "i8"]},
 ]},
{"type": "statement", "section": SS, "title": "Next: Chapter 27",
 "text": "Governance and security: who may read which data, how access is audited, and how secrets and personal data are protected.",
 "sub": "Same subscription, same workspace, same cost discipline: performed where the budget allows, documented only where it doesn't, and always labelled.",
 "steps": [
  {"say": "That's Chapter Twenty Six. Next, Chapter Twenty Seven: governance and security. Who may read which data, how access is granted and audited in Unity Catalog, and how secrets and personal data are protected. Same subscription, same workspace, and the same cost discipline: performed where the budget allows, documented only where it doesn't, and always labelled. Thank you for watching. See you in Chapter Twenty Seven.", "show": ["s", "sub"]},
 ]},
]
