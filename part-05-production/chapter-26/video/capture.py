# Chapter 26: real runs against the course's Azure subscription and Databricks workspace, plus VS Code screenshots.
# Paid job runs are NOT re-run here: their real records were pulled back from Databricks (../recorded/: Jobs API task
# timings and the driver logs Databricks delivered to the log volumes). Everything cheap runs live: listings, SQL on the
# warehouse, the idempotent setup scripts, the local build and tests.
import os, sys, json, subprocess, shutil, time, re, glob
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(HERE, "shots"); os.makedirs(OUT, exist_ok=True)
REPO = os.path.abspath(os.path.join(HERE, "..", "..", "..")); sys.path.insert(0, os.path.join(REPO, "video-assets", "engine")); from vscode import VS
CODE = os.path.join(HERE, "..", "code", "cloud-claims"); OPS = os.path.join(CODE, "ops"); REC = os.path.join(HERE, "..", "recorded")
WS = "/home/claude/work/ws26"; AP = f"{WS}/cloud-claims"
ENV = dict(os.environ); ENV["PATH"] = os.path.expanduser("~/.local/bin") + ":" + ENV["PATH"]; ENV["PYTHONWARNINGS"] = "ignore"
B, R = {}, {"sh": {}}
MASK = [l.split("=", 1)[1].strip() for f in ("local.env", "sql.env") if os.path.exists(f"{OPS}/{f}")
        for l in open(f"{OPS}/{f}") if "=" in l and any(k in l for k in ("SECRET", "PASSWORD"))]
def clean(s):
    s = re.sub(r"\x1b\[[0-9;]*[A-Za-z]", "", s)
    for m in MASK: s = s.replace(m, "********")
    s = s.replace(os.path.abspath(CODE) + "/", "")
    return "\n".join(l for l in s.split("\n") if "aitools install" not in l and "claude-code-hint" not in l and not l.startswith("WARNING:") and not l.startswith("Picked up ") and "SyntaxWarning" not in l and "excludedActions" not in l).rstrip()
def sh(name, cmd, cwd=None, show=None):
    p = subprocess.run(["bash", "-c", f". {OPS}/env.sh >/dev/null 2>&1; {cmd}"], cwd=cwd or CODE, capture_output=True, text=True, env=ENV)
    R["sh"][name] = {"cmd": show or cmd, "out": clean(p.stdout + p.stderr), "code": p.returncode}; print(name, p.returncode, flush=True)
def rec(name, show, text):
    R["sh"][name] = {"cmd": show, "out": clean(text), "code": 0, "recorded": True}; print(name, "recorded", flush=True)
def ln(path, s):
    hits = [i + 1 for i, l in enumerate(open(path).read().split("\n")) if s in l]; assert hits, (path, s); return hits[0]
def shotbox(v, rel, shot, boxes, top=None):
    path = f"{AP}/{rel}"; spans = []
    for b in boxes:
        key, a, e = b[0], b[1], (b[2] if len(b) > 2 else None)
        s0 = ln(path, a); s1 = ln(path, e) if e else s0; assert s1 >= s0, (shot, key); spans.append((key, s0, s1))
    t = top or max(1, min(s for _, s, _ in spans) - 2)
    if max(e for _, _, e in spans) - t > 26: t = max(e for _, _, e in spans) - 26
    assert t <= min(s for _, s, _ in spans), (shot, t, spans)
    v.open(rel, top=t); v.wait(800); v.shot(f"{OUT}/{shot}.png")
    for key, s0, s1 in spans: B[key] = v.line_box(s0, s1)
def dump(): json.dump(B, open(f"{OUT}/boxes.json", "w"), indent=1); json.dump(R, open(f"{OUT}/runs.json", "w"), indent=1)
SBT = "sbt -Dsbt.color=false"
TESTS = "grep -E '^\\[info\\] [A-Za-z]+Spec:|^\\[info\\] - |^\\[info\\] Tests:|^\\[error\\] ' | sed -E 's/^\\[info\\] //'"
EXCL = {"files.exclude": {"**/target": True, "**/project/project": True, "**/.bsp": True, "**/.metals": True, "**/.bloop": True, "**/.vscode": True, "**/project/target": True, "**/__pycache__": True, "**/ops/.azure": True}}

def azure():
    sh("rg", "az group show -n $AZURE_RESOURCE_GROUP --query '{name:name, location:location, state:properties.provisioningState}' -o table && "
             "az resource list -g $AZURE_RESOURCE_GROUP --query '[].{name:name, location:location}' -o table",
       show="az group show -n rg-scala-spark-course -o table; az resource list -g rg-scala-spark-course -o table")
    sh("storage", "az storage account show -g $AZURE_RESOURCE_GROUP -n stscalacourse1a4668 --query '{name:name, kind:kind, sku:sku.name, hierarchicalNamespace:isHnsEnabled, publicBlobAccess:allowBlobPublicAccess, minTls:minimumTlsVersion}' -o table",
       show="az storage account show -n stscalacourse1a4668 -o table")
    sh("storage_access", "bash infra/10-storage-access.sh", show="infra/10-storage-access.sh")
    sh("lake_files", "az storage fs file list -f landing --path claims --account-name stscalacourse1a4668 --auth-mode login --query '[].{file:name, bytes:contentLength}' -o table",
       show="az storage fs file list -f landing --path claims --account-name stscalacourse1a4668 --auth-mode login -o table")
    sh("sqlinfo", "az sql db show -g $AZURE_RESOURCE_GROUP -s sql-scala-course-1a4668-centralus -n claims --query '{db:name, location:location, sku:currentSku.name, maxVCores:currentSku.capacity, free:useFreeLimit, whenFreeUsedUp:freeLimitExhaustionBehavior}' -o table && echo && "
                  "az sql server firewall-rule list -g $AZURE_RESOURCE_GROUP -s sql-scala-course-1a4668-centralus --query '[].{rule:name, from:startIpAddress, to:endIpAddress}' -o table",
       show="az sql db show -s sql-scala-course-1a4668-centralus -n claims -o table; az sql server firewall-rule list -s sql-scala-course-1a4668-centralus -o table")

def workspace():
    sh("workspace", "az resource show -g $AZURE_RESOURCE_GROUP -n dbw-scala-course --resource-type Microsoft.Databricks/workspaces --query '{sku:sku.name, url:properties.workspaceUrl, noPublicIp:properties.parameters.enableNoPublicIp.value, managedResourceGroup:properties.managedResourceGroupId}' -o json | sed -E 's#/subscriptions/[^/]+/resourceGroups/#…/resourceGroups/#' && "
                    "databricks current-user me -o json | python3 -c \"import sys,json; d=json.load(sys.stdin); print('signed in as', d['userName'], '(service principal), groups:', ', '.join(g['display'] for g in d['groups']))\" && "
                    "databricks catalogs list -o json | python3 -c \"import sys,json; print('catalogs:', ', '.join(sorted(c['name'] for c in json.load(sys.stdin))))\"",
       show="az resource show -n dbw-scala-course --resource-type Microsoft.Databricks/workspaces; databricks current-user me; databricks catalogs list")

def unity():
    sh("uc", "bash infra/20-unity-catalog.sh", show="infra/20-unity-catalog.sh")
    sh("runtimes", "databricks clusters spark-versions -o json | python3 -c \"import sys,json; [print(x['key'].ljust(20), x['name']) for x in sorted(json.load(sys.stdin)['versions'], key=lambda x: x['key'], reverse=True) if not any(s in x['key'] for s in ('ml', 'photon', 'aarch', 'gpu'))]\" | head -9",
       show="databricks clusters spark-versions   # without ML / Photon / GPU variants")

def build():
    shutil.rmtree(WS, ignore_errors=True); shutil.copytree(os.path.join(HERE, "..", "code"), WS, ignore=shutil.ignore_patterns("target", ".bloop", ".metals", ".bsp", ".vscode", "data", ".azure", "local.env", "sql.env", "__pycache__"))
    sh("tests", f"{SBT} test </dev/null 2>&1 | {TESTS}", cwd=AP, show="sbt test     # the Chapter 25 unit tests, against Spark 4.1.0")
    sh("package", f"{SBT} package </dev/null 2>&1 | tail -n 1 | sed -E 's/, completed .*//'; ls -l target/*.jar | awk '{{print $5, $9}}'; "
                  "echo; jar tf target/cloud-claims-*.jar | grep -E '^cloud/[A-Za-z]+\\.class$'; echo \"total entries: $(jar tf target/cloud-claims-*.jar | wc -l)   org/apache/spark entries: $(jar tf target/cloud-claims-*.jar | grep -c '^org/apache/spark' || true)\"",
       cwd=AP, show="sbt package; ls -l target/*.jar; jar tf target/cloud-claims-1.0.4.jar")

def deploy():
    sh("deploy", f"cp {AP}/target/cloud-claims-1.0.4.jar target/ 2>/dev/null || (mkdir -p target && cp {AP}/target/cloud-claims-1.0.4.jar target/); bash infra/30-deploy.sh dev", show="infra/30-deploy.sh dev")

def recorded():
    runs = sorted((json.load(open(f)) for f in glob.glob(f"{REC}/runs/*.json")), key=lambda r: r["start"])
    def table(r):
        out = [f"run {r['run_id']}  {r['job']}  {r['start']} -> {r['end'][11:]}  {r['result']}", "task              start     end       setup    run  result"]
        out += [f"{t['task']:17} {t['start'][11:]}  {t['end'][11:]}  {t['setup_s']:4d} s {t['run_s']:4d} s  {t['result']}" for t in r["tasks"]]
        return "\n".join(out)
    rec("run1", "databricks jobs get-run 1099737371516625   # first dev run, as recorded by the Jobs API", table(runs[0]))
    log = lambda cl, pat: "\n".join(l.strip() for l in open(f"{REC}/logs/{cl}.stdout.txt") if re.search(pat, l))
    rec("probe", "grep <probe lines> /Volumes/claims_dev/ops/logs/1201-192806-wcvvejej/driver/stdout",
        log("1201-192806-wcvvejej", r"^(databricks_runtime|spark|scala|java|delta|mssql_jdbc_driver|node_type|cores_available|driver_memory_max|spark\.master|current_user|current_catalog) "))
    rec("run1_log", "grep '\"event\":\"done\"' /Volumes/claims_dev/ops/logs/1201-182055-8ffpqv23/driver/stdout", log("1201-182055-8ffpqv23", r'"event":"(done|to_sql)"'))
    rec("quarantine1", "sql.sh \"SELECT issue, count(*) AS n FROM claims_dev.silver.claims_quarantine LATERAL VIEW explode(issues) AS issue WHERE load_day = '2026-11-01' GROUP BY issue ORDER BY n DESC\"",
        open(f"{REC}/quarantine_run1.txt").read())
    rec("run2_log", "grep '\"event\":\"done\"' /Volumes/claims_dev/ops/logs/1201-184228-v1w0rhdn/driver/stdout", log("1201-184228-v1w0rhdn", r'"event":"(done|to_sql)"'))
    rec("bench", "grep jdbc_write|round_trip …/1201-185415-vr1emn5n/driver/stdout …/1201-190558-6hgnoi4b/driver/stdout",
        log("1201-185415-vr1emn5n", r'"event":"(jdbc_write|round_trip)"') + "\n" + log("1201-190558-6hgnoi4b", r'"event":"(jdbc_write|round_trip)"'))
    rec("dev_sql", "grep '\"event\":\"to_sql\"' /Volumes/claims_dev/ops/logs/1201-192806-wcvvejej/driver/stdout", log("1201-192806-wcvvejej", r'"event":"to_sql"'))

def warehouse():
    q = lambda name, sql, cols=None: sh(name, (f"COLS={cols} " if cols else "") + f"bash ops/sql.sh \"{sql}\"", show=f"sql.sh \"{sql}\"")
    q("tables", "SELECT table_catalog, table_schema, table_name, data_source_format FROM system.information_schema.tables WHERE table_catalog LIKE 'claims_%' AND table_schema <> 'information_schema' ORDER BY 1,2,3")
    sh("detail", "COLS=format,location,numFiles,sizeInBytes,minReaderVersion,minWriterVersion bash ops/sql.sh \"DESCRIBE DETAIL claims_prod.silver.claims\" | sed -E 's#abfss://lake@stscalacourse1a4668.dfs.core.windows.net#abfss://lake@stscalacourse1a4668…#' | python3 -c \"import sys; L=[l for l in sys.stdin.read().split(chr(10)) if l.strip()]; h=L[0].split(); v=L[2].split(); [print(k.ljust(18), x) for k, x in zip(h, v)]\"",
       show="sql.sh \"DESCRIBE DETAIL claims_prod.silver.claims\"   # selected columns, one per line")
    q("runlog", "SELECT run_id, day, read, valid, quarantined, silver_rows, gold_rows, total_ms FROM claims_prod.ops.run_log ORDER BY finished_at")
    q("compare", "SELECT 'dev' AS env, count(*) AS silver_rows, sum(amount) AS amount FROM claims_dev.silver.claims UNION ALL SELECT 'prod', count(*), sum(amount) FROM claims_prod.silver.claims")
    q("history", "SELECT version, operation, operationMetrics.numTargetRowsInserted AS inserted, operationMetrics.numTargetRowsUpdated AS updated FROM (DESCRIBE HISTORY claims_prod.silver.claims) ORDER BY version")
    sh("whinfo", "databricks warehouses list -o json | python3 -c \"import sys,json; w=json.load(sys.stdin)[0]; print('name      ', w['name']); print('size      ', w['cluster_size'], '(4 DBU/h)'); print('serverless', w['enable_serverless_compute']); print('auto-stop ', w['auto_stop_mins'], 'min'); print('jdbc      ', w['jdbc_url'].split(';')[0], '…;httpPath=' + w['odbc_params']['path'])\"",
       show="databricks warehouses list")

def solsql():
    q = lambda name, sql: sh(name, f"bash ops/sql.sh \"{sql}\"", show=f"sql.sh \"{sql}\"")
    body = "\n".join(l for l in open(os.path.join(HERE, "..", "code", "solutions", "queries.sql")) if not l.startswith("--"))
    for i, stmt in enumerate(x.strip() for x in body.split(";") if x.strip()): q(f"sol_b{i + 1}", " ".join(stmt.split()))
    for k in [k for k in R["sh"] if k.startswith("sol_b") and int(k[5:]) > i + 1]: del R["sh"][k]

def solutions():
    shutil.rmtree("/home/claude/work/solved26", ignore_errors=True); shutil.copytree(AP, "/home/claude/work/solved26", ignore=shutil.ignore_patterns("target"))
    S = os.path.join(HERE, "..", "code", "solutions")
    shutil.copy(f"{S}/QualityGate.scala", "/home/claude/work/solved26/src/main/scala/cloud/"); shutil.copy(f"{S}/QualityGateSpec.scala", "/home/claude/work/solved26/src/test/scala/cloud/")
    sh("sol_a", f"{SBT} \"testOnly cloud.QualityGateSpec\" </dev/null 2>&1 | {TESTS}", cwd="/home/claude/work/solved26", show="sbt \"testOnly cloud.QualityGateSpec\"   # with the solution files added")
    sh("sol_c", f"python3 {S}/cost_estimate.py", show="python3 solutions/cost_estimate.py")

def code():
    for d in (".metals", ".bloop", ".bsp", ".vscode"): shutil.rmtree(f"{AP}/{d}", ignore_errors=True)
    v = VS(AP, 8940, EXCL); v.open("build.sbt", top=1); R["metals"] = v.import_build(1500)
    M = "src/main/scala/cloud"
    shotbox(v, "build.sbt", "c_build", [("bd_runtime", "ThisBuild / scalaVersion", "val sparkVersion = "), ("bd_spark", "\"org.apache.spark\" %% \"spark-sql\"", None), ("bd_jar", "Compile / packageBin / artifactPath", None)], top=3)
    shotbox(v, "build.sbt", "c_opens", [("bd_opens", "// Spark on Java 17+ needs these modules opened", ".map(p => s\"--add-opens")], top=8)
    shotbox(v, f"{M}/CloudPipeline.scala", "c_pipe_in", [("cp_doc", "/** The Chapter 25 claims pipeline, deployed", "* Every table write is idempotent"), ("cp_read", "val pattern = s\"$landing/claims_$day*.csv\"", "throw new IllegalArgumentException"), ("cp_bronze", "timed(\"bronze\") {", "saveAsTable(t(\"bronze.claims_raw\"))")], top=6)
    shotbox(v, f"{M}/CloudPipeline.scala", "c_pipe_merge", [("cp_merge", "spark.sql(s\"CREATE TABLE IF NOT EXISTS", "WHEN NOT MATCHED THEN INSERT *"), ("cp_gold", "timed(\"gold\")", None), ("cp_recon", "require(r.valid + r.quarantined == r.read", None)], top=38)
    shotbox(v, f"{M}/CloudPipeline.scala", "c_pipe_main", [("cp_session", "val spark = SparkSession.builder().getOrCreate()", None), ("cp_runlog", ".write.format(\"delta\").mode(\"append\").saveAsTable(s\"${a(\"catalog\")}.ops.run_log\")", None)], top=55)
    shotbox(v, f"{M}/ToSql.scala", "c_tosql", [("ts_secret", "props.put(\"user\", a(\"user\")); props.put(\"password\"", None), ("ts_write", "// measured in SqlBench", ".jdbc(url, a(\"table\"), props)"), ("ts_recon", "require(n1 == n2", None)], top=6)
    shotbox(v, "jobs/render.py", "c_job_cluster", [("jr_cluster", "\"spark_version\": \"18.x-scala2.13\"", "\"num_workers\": 0"), ("jr_secret", "\"spark.claims.sql.password\": \"{{secrets/claims/sql-password}}\"", None), ("jr_identity", "\"data_security_mode\": \"SINGLE_USER\"", None), ("jr_logs", "\"cluster_log_conf\"", None)], top=36)
    shotbox(v, "jobs/render.py", "c_job_tasks", [("jr_task", "def task(key, main, params, after=None):", "return t"), ("jr_tasks", "tasks = [task(\"probe\"", "task(\"day_3_rerun\"")], top=10)
    shotbox(v, "infra/10-storage-access.sh", "c_infra_10", [("in_connector", "echo \"== access connector", "--properties"), ("in_rbac", "BLOB_CONTRIBUTOR=", "assign \"$SP_OBJECT_ID\"")], top=12)
    shotbox(v, "infra/20-unity-catalog.sh", "c_infra_20", [("uc_cred", "databricks storage-credentials create", None), ("uc_loc", "databricks external-locations create", None), ("uc_cat", "databricks catalogs create \"claims_$env\"", "databricks volumes create")], top=8)
    shotbox(v, "notebooks/explore_claims.scala", "c_notebook", [("nb_widget", "dbutils.widgets.text", "val catalog"), ("nb_display", "display(spark.sql(\"SELECT day", None)], top=1)
    v.close()

if __name__ == "__main__":
    if os.path.exists(f"{OUT}/boxes.json"): B = json.load(open(f"{OUT}/boxes.json"))
    if os.path.exists(f"{OUT}/runs.json"): R = json.load(open(f"{OUT}/runs.json"))
    for f in os.environ.get("ONLY", "azure,unity,build,deploy,recorded,warehouse,solutions,code").split(","): globals()[f](); dump()
