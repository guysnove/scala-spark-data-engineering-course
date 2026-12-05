import json
from common import *

SD = "Deploying the Scala JAR"

def _done(key):
    rows = []
    for l in SH(key).split("\n"):
        if '"event":"done"' in l:
            d = json.loads(l[l.index("{"):]); rows.append([d["day"] + (" (re-run)" if d["run"].endswith("rerun") else ""), f"{d['read']:,}", f"{d['valid']:,}", f"{d['quarantined']:,}", f"{d['silver_rows']:,}", f"{d['gold_rows']:,}", f"{d['total_ms']/1000:.1f} s"])
    return rows

SCENES = [
{"type": "flow", "section": SD, "title": "How a JAR task runs on Databricks", "grid": [5, 1], "box_w": 270, "box_h": 160,
 "nodes": [{"id": "b", "label": "sbt package", "sub": "cloud-claims-1.0.4.jar", "pos": [0, 0], "color": "gray"},
           {"id": "v", "label": "UC volume", "sub": "/Volumes/…/ops/artifacts", "pos": [1, 0], "color": "orange"},
           {"id": "j", "label": "job", "sub": "tasks + one job cluster", "pos": [2, 0], "color": "purple"},
           {"id": "c", "label": "cluster driver", "sub": "loads the JAR, calls main()", "pos": [3, 0], "color": "blue"},
           {"id": "o", "label": "outputs", "sub": "Delta tables, logs in a volume", "pos": [4, 0], "color": "green"}],
 "edges": [["b", "v", ""], ["v", "j", ""], ["j", "c", ""], ["c", "o", ""]],
 "steps": [
  {"say": "How a compiled Spark application runs on Databricks. We build the JAR, and copy it into a Unity Catalog volume, where it's governed like data. A job definition lists tasks; each task names a main class, its parameters, and the JAR.", "show": ["b", "v", "j", "e1", "e2"]},
  {"say": "When the job runs, Databricks creates the job cluster, attaches the JAR to it, and calls main on the driver. Our code asks for the session the cluster already has, does its work, writes Delta tables, and prints to standard out, which Databricks delivers to a log volume. When the last task finishes, the cluster is deleted.", "show": ["c", "o", "e3", "e4"]},
 ]},
vs(SD, "The pipeline's edges: ADLS in, Unity Catalog tables out", {"s1": "c_pipe_in"}, [
  {"say": "The pipeline class. Its Transform functions are copied from Chapter Twenty Five: what changed are the edges. Input: CSV files in A D L S, through the external location. Output: Unity Catalog tables with three part names. The catalog is a parameter, so one JAR serves dev and prod.", "show": ["s1", "b1"]},
  {"say": "Reading: a path pattern for the day's files. If none match, Spark throws an AnalysisException with PATH NOT FOUND, which we turn into a clear message: fail loudly, as in Chapter Twenty Five.", "show": ["b2"]},
  {"say": "Bronze: written with replaceWhere on the load day. A re run replaces that day's rows instead of appending them again, so every table is now idempotent, bronze included.", "show": ["b3"]},
 ], {"b1": ("cp_doc", "one JAR, any catalog"), "b2": ("cp_read", "ADLS input; fail loudly"), "b3": ("cp_bronze", "idempotent bronze")}),
vs(SD, "MERGE in SQL, gold, and a reconciliation that can fail the job", {"s1": "c_pipe_merge"}, [
  {"say": "Silver: MERGE INTO, written in SQL rather than with the Delta library, because on Databricks Delta is part of the runtime; the same rule as Chapter Twenty Five: update only when the incoming version is newer, or the same version updated later.", "show": ["s1", "b1"]},
  {"say": "Gold recomputed. And reconciliation as a requirement: if valid plus quarantined doesn't equal read, the task fails, and so does the job.", "show": ["b2", "b3"]},
 ], {"b1": ("cp_merge", "MERGE INTO, in SQL"), "b2": ("cp_gold", "gold"), "b3": ("cp_recon", "reconcile or fail")}),
vs(SD, "main(): no master, no configuration", {"s1": "c_pipe_main"}, [
  {"say": "And main. SparkSession builder get or create, with no master and no configuration: on Databricks, the session belongs to the cluster, and a JAR must not create its own. Locally in earlier chapters we set master local; here, that would be a bug.", "show": ["s1", "b1"]},
  {"say": "At the end, one row per run appended to the run log table: counts, timings, the Spark version. Logs on disk disappear with the cluster; a table stays.", "show": ["b2"]},
 ], {"b1": ("cp_session", "the cluster's session"), "b2": ("cp_runlog", "a run log table")}),
vs(SD, "The job, as code: one cluster, a service principal, secrets by reference", {"s1": "c_job_cluster"}, [
  {"say": "The job definition is code too: a small Python script renders the Jobs A P I JSON for an environment. The job cluster: runtime eighteen L T S, one D4ds v5, zero workers: a single node cluster, because the free subscription allows four cores in total.", "show": ["s1", "b1"]},
  {"say": "The SQL password is not in this file. The value is a reference to a Databricks secret, secrets slash claims slash sql password, resolved on the cluster, and redacted in logs.", "show": ["b2"]},
  {"say": "Dedicated access mode, for our service principal: the cluster runs only as that identity, which Unity Catalog requires for this kind of compute running a JAR. And cluster logs are delivered to a volume, so we can read them after the cluster is gone.", "show": ["b3", "b4"]},
 ], {"b1": ("jr_cluster", "single node, DBR 18 LTS"), "b2": ("jr_secret", "a secret reference"), "b3": ("jr_identity", "runs as the service principal"), "b4": ("jr_logs", "logs to a volume")}),
vs(SD, "Tasks: probe, three days, and a re-run", {"s1": "c_job_tasks"}, [
  {"say": "Each task names a main class, parameters, and the JAR in the environment's volume, and depends on the one before. A job run id goes into each run id, so a log line leads back to its run.", "show": ["s1", "b1"]},
  {"say": "The tasks: Probe first; then day one, two and three; then day three again, on purpose, to prove the re run changes nothing.", "show": ["b2"]},
 ], {"b1": ("jr_task", "a JAR task"), "b2": ("jr_tasks", "the task chain")}),
term(SD, "Deploy: files, JAR, notebook, job", "deploy", [
  {"say": "The deploy script for dev. Landing files: already there, so nothing is uploaded. The JAR, version one point zero point four, copied to the volume, next to every earlier version. The notebook, which we'll meet later, imported to the workspace. And the job, updated to this definition: seven tasks, with the notebook and the Azure SQL publish both after the re run.", "show": ["l1"]},
 ], width=124),
term(SD, "The first run", "run1", [
  {"say": "The first real run, on the first of December. The probe waited more than ten minutes for its cluster: six hundred and twenty three seconds of setup, the time to find and start a machine. Then every task succeeded, each day in about forty seconds, and the publish to Azure SQL took four and a half minutes. Everything green. But green doesn't mean right.", "show": ["l1"]},
 ], width=110),
{"type": "table", "section": SD, "title": "Run 1: green, but look at 'quarantined'", "cols": ["Day", "Read", "Valid", "Quarantined", "Silver", "Gold", "Time"], "widths": [2.6, 1.6, 1.6, 1.9, 1.6, 1.4, 1.2],
 "rows": _done("run1_log"),
 "steps": [
  {"say": "The run log of that first run. Each day: three hundred thousand rows read. Quarantined: ninety eight thousand, ninety four thousand, ninety thousand. A third of every file. We planted errors in about one per cent of rows.", "show": ["r1", "r2", "r3"]},
  {"say": "And the re run of day three: identical counts, so idempotence works. But a third of the data being rejected is a finding, not a success.", "show": ["r4"]},
 ]},
term(SD, "Why? Ask the quarantine table", "quarantine1", [
  {"say": "So we asked the quarantine table, through the SQL warehouse: which rule did these rows break? Ninety six thousand of them on day one: future service date. The others, about five hundred each, are exactly the errors we planted.", "show": ["l1"]},
  {"say": "The cause was our own data generator: it gave claims service dates up to the end of November, in a file that arrived on the first. The pipeline was right to refuse them. We fixed the generator: care happens before the claim arrives. This is why the quarantine keeps the list of broken rules: the diagnosis took one query."},
 ], width=100),
{"type": "table", "section": SD, "title": "Run 2, after fixing the generator", "cols": ["Day", "Read", "Valid", "Quarantined", "Silver", "Gold", "Time"], "widths": [2.6, 1.6, 1.6, 1.9, 1.6, 1.4, 1.2],
 "rows": _done("run2_log"),
 "steps": [
  {"say": "The second run, with the corrected files. About three thousand quarantined per day: one per cent, as planted. Silver grows to seven hundred forty two thousand, two hundred ninety claims, because later days contain new versions of earlier claims.", "show": ["r1", "r2", "r3"]},
  {"say": "And the re run of day three: identical. Valid plus quarantined equals read, on every line.", "show": ["r4"]},
 ]},
]
