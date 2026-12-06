# Chapter 29: real runs against the course's Azure subscription and Databricks workspace, plus VS Code screenshots.
# The incidents and paid job runs are NOT re-run here: their records were kept while they happened (../recorded/: Jobs API
# runs, ops tables, driver logs, Delta history). Everything cheap runs live: SQL on the warehouse, the cost API, listings,
# the local build, tests and solutions.
import os, sys, json, subprocess, shutil, time, re, glob
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(HERE, "shots"); os.makedirs(OUT, exist_ok=True)
REPO = os.path.abspath(os.path.join(HERE, "..", "..", "..")); sys.path.insert(0, os.path.join(REPO, "video-assets", "engine")); from vscode import VS
CODE = os.path.join(HERE, "..", "code", "claims-platform"); OPS = os.path.join(CODE, "ops"); REC = os.path.join(HERE, "..", "recorded")
WS = "/home/claude/work/ws29"; AP = f"{WS}/claims-platform"; REPO_ROOT = os.path.abspath(os.path.join(HERE, "..", "..", ".."))
ENV = dict(os.environ); ENV["PATH"] = os.path.expanduser("~/.local/bin") + ":" + ENV["PATH"]; ENV["PYTHONWARNINGS"] = "ignore"
B, R = {}, {"sh": {}}
MASK = [l.split("=", 1)[1].strip() for f in ("local.env", "sql.env") if os.path.exists(f"{OPS}/{f}")
        for l in open(f"{OPS}/{f}") if "=" in l and any(k in l for k in ("SECRET", "PASSWORD"))]
MASK += [open(f).read().strip() for f in glob.glob(f"{OPS}/.secrets/*")]      # role secrets (refreshed by sql_as.sh)
def refresh_mask():
    MASK.extend(open(f).read().strip() for f in glob.glob(f"{OPS}/.secrets/*"))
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
    if v is None: print("ok", shot, t, spans); return
    v.open(rel, top=t); v.wait(800); v.shot(f"{OUT}/{shot}.png")
    for key, s0, s1 in spans: B[key] = v.line_box(s0, s1)
def dump(): json.dump(B, open(f"{OUT}/boxes.json", "w"), indent=1); json.dump(R, open(f"{OUT}/runs.json", "w"), indent=1)
SBT = "sbt -Dsbt.color=false"
TESTS = "grep -E '^\\[info\\] [A-Za-z]+Spec:|^\\[info\\] - |^\\[info\\] Tests:|^\\[error\\] ' | sed -E 's/^\\[info\\] //'"
EXCL = {"files.exclude": {"**/target": True, "**/project/project": True, "**/.bsp": True, "**/.metals": True, "**/.bloop": True, "**/.vscode": True, "**/project/target": True, "**/__pycache__": True, "**/ops/.azure": True, "**/ops/.secrets": True}}


ROLES = {l.split("=")[1].strip(): l.split("=")[0] for l in open(f"{OPS}/roles.txt") if "=" in l}
NAMES = {"30b2a00f-aa85-49b9-97a0-5fcdfbf1ab5e": "claims-cicd-nonprod", "9000130e-94a0-4fa9-af6d-779868d27cdd": "claims-cicd-prod"}
def named(t):                                   # application ids -> readable names (ops/roles.txt; CI identities by name)
    for app, role in list(NAMES.items()) + [(a, r) for a, r in ROLES.items() if not r.startswith("claims-pipeline")]: t = re.sub(re.escape(app[:13]) + r"[0-9a-f-]*", role, t)
    return realign(t)
def realign(t):                                 # re-pad a table printed by sql.sh after names changed width
    L = t.split("\n")
    if len(L) < 3 or not set(L[1].replace(" ", "")) <= {"-"} or not L[1].strip(): return t
    rows = [re.split(r"\s{2,}", l.rstrip()) for l in L if not l.startswith("(")]
    n = len(rows[0]); body = [r for i, r in enumerate(rows) if i != 1 and len(r) == n]
    if len(body) != len(rows) - 1: return t
    w = [max(len(r[i]) for r in body) for i in range(n)]
    fmt = lambda r: "  ".join(x.ljust(w[i]) for i, x in enumerate(r)).rstrip()
    return "\n".join([fmt(body[0]), "  ".join("-" * x for x in w)] + [fmt(r) for r in body[1:]] + [l for l in L if l.startswith("(")])
def q(name, sql, cols=None, as_=None, rename=True):
    if as_:
        sh(name, f"bash ops/sql_as.sh {as_} \"{sql}\"", show=f"sql_as.sh {as_} \"{sql}\""); refresh_mask(); R["sh"][name]["out"] = clean(R["sh"][name]["out"])
    else:
        sh(name, (f"COLS={cols} " if cols else "") + f"bash ops/sql.sh \"{sql}\"", show=f"sql.sh \"{sql}\"")
    if rename: R["sh"][name]["out"] = named(R["sh"][name]["out"])



def local():
    shutil.rmtree(WS, ignore_errors=True); shutil.copytree(os.path.join(HERE, "..", "code"), WS, ignore=shutil.ignore_patterns("target", ".bloop", ".metals", ".bsp", ".vscode", "data", ".azure", "local.env", "sql.env", "__pycache__", ".secrets", ".terraform", ".databricks"))
    sh("tests", f"{SBT} test </dev/null 2>&1 | grep -E '^\\[info\\] Tests:|^\\[info\\] [A-Za-z]+Spec:' | sed -E 's/^\\[info\\] //' | paste -sd ' ' | sed 's/: /:/g; s/Spec:/Spec  /g' | fold -s -w 110; echo",
       cwd=AP, show="sbt test     # 54 tests: the pipeline, governance, and now the observability code")
    sh("obs_tests", f"{SBT} 'testOnly obs.*' </dev/null 2>&1 | {TESTS}", cwd=AP, show="sbt \"testOnly obs.*\"     # the checks, the monitor's profile, the stage metrics listener")
    sh("solutions", "JAVA_TOOL_OPTIONS=\"$JAVA_TOOL_OPTIONS -Dstdout.encoding=UTF-8\" bash ../solutions/run.sh 2>&1 | grep -E '^\\[info\\] (- |  \\+|Tests:)' | sed -E 's/^\\[info\\] //'",
       cwd=CODE, show="code/solutions/run.sh     # the three exercise solutions, on a copy of the project")

def cloud():
    q("health3", "SELECT check_name, status, observed, threshold FROM claims_dev.ops.health WHERE run_id = '600154230024492-monitor' ORDER BY check_name")
    q("phases3", "SELECT split(phase, ' - ')[0] AS phase, count(*) AS stages, sum(tasks) AS tasks, round(sum(executor_run_ms)/1000,1) AS executor_s, round(sum(shuffle_write_bytes)/1048576,1) AS shuffle_mb, sum(spill_disk_bytes) AS spill_bytes, round(sum(input_bytes)/1048576,1) AS input_mb FROM claims_dev.ops.stage_metrics WHERE run_id = '600154230024492-day_3' AND phase <> 'metrics' GROUP BY 1 ORDER BY executor_s DESC")
    q("stages_raw", "SELECT stage_id, split(phase, ' - ')[0] AS phase, tasks, duration_ms, executor_run_ms, executor_cpu_ms, gc_ms, shuffle_read_bytes, shuffle_write_bytes FROM claims_dev.ops.stage_metrics WHERE run_id = '600154230024492-day_3' AND phase LIKE 'merge%' ORDER BY stage_id LIMIT 6")
    sh("driverlog", "cd /tmp; C=$(databricks jobs get-run 600154230024492 -o json | jq -r '.tasks[] | select(.task_key==\"day_3\") | .cluster_instance.cluster_id'); databricks fs cat dbfs:/Volumes/claims_dev/ops/logs/$C/driver/stdout | grep '^{' | grep '600154230024492-day_3' | grep -v 'phase\":\"[a-z]* - ' | cut -c1-200",
       show="databricks fs cat /Volumes/claims_dev/ops/logs/<cluster>/driver/stdout | grep day_3     # the structured log, delivered by Databricks")
    sh("dailyjob", f"cd /tmp; databricks jobs get 1022657617208331 -o json | jq -r -f {HERE}/dailyjob.jq", show="databricks jobs get 1022657617208331     # claims-daily-dev, as deployed by the bundle")
    sh("dashboard", "cd /tmp; databricks lakeview list -o json | jq -r '.[] | select(.display_name | startswith(\"Claims operations\")) | \"\\(.display_name)  \\(.dashboard_id)  \\(.path)  \\(.lifecycle_state)\"'; "
                    "databricks lakeview get 01f1f18de4391d879ed506c772b0df36 -o json | jq -r '.serialized_dashboard | fromjson | .datasets[] | \"  dataset \\(.name): \\(.displayName)\"'",
       show="databricks lakeview list; databricks lakeview get …     # the dashboard, created by ops/dashboard/publish.py")
    q("dash_runs", "SELECT day, read AS rows_read, quarantined, round(100.0 * quarantined / read, 2) AS quarantine_pct, round(total_ms / 1000.0, 1) AS load_seconds, finished_at FROM (SELECT *, row_number() OVER (PARTITION BY day ORDER BY finished_at DESC) AS n FROM claims_dev.ops.run_log) WHERE n = 1 ORDER BY day")
    q("dash_alerts", "SELECT checked_at, day, check_name, status, observed FROM claims_dev.ops.alerts ORDER BY checked_at")
    q("lineage", "SELECT source_file, count(*) AS claims, round(avg(amount), 2) AS mean_amount, min(updated_at) AS first_update, max(updated_at) AS last_update FROM claims_dev.silver.claims GROUP BY source_file ORDER BY source_file")
    sh("cost_services", "bash ops/cost.sh 2026-11-01 2026-12-07 rg services", show="ops/cost.sh 2026-11-01 2026-12-07 rg services     # the course resource group, from Azure's bill")
    time.sleep(5)
    sh("cost_meters", "bash ops/cost.sh 2026-11-01 2026-12-07 rg meters", show="ops/cost.sh 2026-11-01 2026-12-07 rg meters     # Azure Databricks, by kind of DBU")
    time.sleep(5)
    sh("cost_daily", "bash ops/cost.sh 2026-11-25 2026-12-07 rg daily", show="ops/cost.sh 2026-11-25 2026-12-07 rg daily     # Azure Databricks, by day")
    time.sleep(5)
    sh("cost_managed", "bash ops/cost.sh 2026-11-01 2026-12-07 managed services 2>&1 | head -2", show="ops/cost.sh 2026-11-01 2026-12-07 managed     # the cluster VMs' resource group")
    sh("idle", "cd /tmp; echo 'clusters:'; databricks clusters list -o json | jq -r '[.[].state] | group_by(.) | map(\"  \\(.[0]): \\(length)\") | .[]'; echo 'SQL warehouse:'; databricks warehouses list -o json | jq -r '.[] | \"  \\(.name)  \\(.cluster_size)  auto-stop \\(.auto_stop_mins) min  \\(.state)\"'",
       show="databricks clusters list; databricks warehouses list     # is anything running that shouldn't be?")
    sh("deploylogs", "cd /tmp; databricks fs ls dbfs:/Volumes/claims_dev/ops/logs/deployments/ | sed 's#^#claims_dev/ops/logs/deployments/#'", show="databricks fs ls /Volumes/claims_dev/ops/logs/deployments/")

def dropcol(t, name):                          # remove one column from a table printed by sql.sh
    L = t.split("\n"); hdr = L[0]; i = hdr.index(name); j = i + len(re.match(r"\S+\s*", hdr[i:]).group(0))
    return "\n".join(l if l.startswith("(") else (l[:i] + l[j:]) for l in L)

def recorded():
    def f(p): return open(f"{REC}/{p}").read().rstrip()
    L = f("deploy/1_dev_1.4.0.log").split("\n")
    rec("deploy140", "ops/ci_deploy.sh dev 1.4.0     # as claims-cicd-nonprod, from a clean copy of the project (6 Dec)",
        "\n".join(l for l in L if not l.startswith("::") and "Warning" not in l and "at sync" not in l and "in databricks.yml" not in l and l.strip() and not l.startswith("exit")))
    rec("i1_timeline", "incident 1: the timeline, as kept", f("incident1/0_timeline.txt"))
    r1 = json.load(open(f"{REC}/incident1/1_run.json"))
    rec("i1_run", "databricks jobs get-run 1107381370796967     # the daily run for 2026-11-04",
        "\n".join([f"run {r1['run_id']}  {r1['run_name']}  day={r1['job_parameters'][0]['value']}  {r1['state']['result_state']}", "task     start     end       setup   run    result"] +
                  [f"{t['task_key']:8} {time.strftime('%H:%M:%S', time.gmtime(t['start_time']/1000))}  {time.strftime('%H:%M:%S', time.gmtime(t['end_time']/1000))}  {t['setup_duration']//1000:4d} s  {t['execution_duration']//1000:3d} s  {t['state']['result_state']}" for t in r1["tasks"]]))
    rec("i1_error", "databricks jobs get-run-output <monitor task run>     # why the run failed", f("incident1/2_monitor_error.txt").split("\n")[0])
    rec("i1_health", "sql.sh \"SELECT … FROM claims_dev.ops.health WHERE day = '2026-11-04'\"", dropcol(f("incident1/3_health.txt"), "day"))
    d = f("incident1/4_diagnosis.txt").split("\n$ ")
    rec("i1_diag1", "sql.sh \"SELECT load_day, count(*), avg(try_cast(amount AS DOUBLE)), … FROM claims_dev.bronze.claims_raw GROUP BY load_day\"", d[0].split("\n", 1)[1])
    rec("i1_diag2", "sql.sh \"SELECT … FROM claims_dev.bronze.claims_raw WHERE version = '1' …\"     # the raw text, day 3 and day 4", d[1].split("\n", 1)[1])
    rec("i1_impact", "sql.sh \"SELECT month, sum(claims), sum(paid) FROM claims_dev.gold.member_month GROUP BY month\"     # during the incident", d[2].split("\n", 1)[1])
    h = f("incident1/5_history.txt").split("\n")
    rec("i1_history", "sql.sh \"DESCRIBE HISTORY claims_dev.silver.claims LIMIT 3\"     # what changed silver, and when",
        realign("\n".join("  ".join(re.split(r"\s{2,}", l.strip().replace("30b2a00f-aa85-49b9-97a0-5fcdfbf1ab5e", "claims-cicd-nonprod"))[:4]) if not l.startswith("(") else l for l in h[1:] if l.strip())) +
        "\n\nversion 56 (the bad load), operationMetrics:\n  numSourceRows 284435 · numTargetRowsInserted 222567 · numTargetRowsUpdated 58961")
    rec("i1_rerun", "after the corrected file: the re-run's checks, and silver", f("incident1/6_rerun_not_enough.txt").replace("$ -- ", "-- "))
    rec("i1_deploy141", "databricks bundle deploy -t dev --var version=1.4.1     # as claims-cicd-nonprod", f("incident1/7_deploy_1.4.1.txt"))
    rec("i1_health141", "sql.sh \"SELECT … FROM claims_dev.ops.health WHERE run_id LIKE '706068899741044%'\"     # monitor 1.4.1, on the unchanged data", f("incident1/9_health_1.4.1.txt"))
    rec("i1_restore", "RESTORE TABLE claims_dev.silver.claims TO VERSION AS OF 55     # as claims-data-owner, the table's owner", f("incident1/10_restore.txt").split("\n", 1)[1])
    rec("i1_recovered", "after restore + reload: every check, silver by file, gold", f("incident1/11_recovered.txt").replace("$ -- ", "-- "))
    rec("i2_timeline", "incident 2: the timeline, as kept", f("incident2/0_timeline.txt"))
    rec("i2_attempts", "databricks jobs get-run 748253190604290     # every task attempt", f("incident2/2_attempts.txt") + "\n\n" + f("incident2/3_errors.txt"))
    rec("i2_health", "sql.sh \"SELECT … FROM claims_dev.ops.health WHERE day = '2026-11-05'\"", f("incident2/4_health.txt"))
    rec("i2_repair1", "databricks jobs repair-run 748253190604290 --rerun-all-failed-tasks     # the file has arrived",
        f("incident2/7_attempts_after_repair.txt") + "\n\n-- the repaired load's driver log:\n" + "\n".join(l[:210] for l in f("incident2/9_repair1_driver_log.txt").split("\n")[:1]))
    rec("i2_repair2", "databricks jobs repair-run --json '{\"run_id\": 748253190604290, \"latest_repair_id\": 112005098564787, \"rerun_tasks\": [\"load\", \"monitor\"], \"job_parameters\": {\"day\": \"2026-11-05\"}}'",
        f("incident2/12_all_attempts.txt") + "\n\n-- the load's driver log:\n" + "\n".join(l[:210] for l in f("incident2/13_repair2_driver_log.txt").split("\n")[:1]))
    rec("i2_final", "sql.sh \"SELECT … FROM claims_dev.ops.health WHERE day = '2026-11-05'\"", f("incident2/14_health_day5.txt"))
    rec("perf_phases", "sql.sh \"… FROM claims_dev.ops.stage_metrics …\"     # time per step: day 3 (3-day job) vs day 4 (daily job)", f("perf/1_phases_day3_vs_day4.txt"))
    rec("perf_runlog", "sql.sh \"SELECT day, run_id, total_ms, phase_ms FROM claims_dev.ops.run_log …\"     # today's loads", f("perf/2_run_log.txt"))
    rec("perf_util", "sql.sh \"SELECT count(*), sum(tasks), sum(executor_run_ms), … FROM claims_dev.ops.stage_metrics WHERE run_id = '352121466386566-load'\"", f("perf/3_utilization_day4.txt"))
    rec("autostop", "the SQL warehouse's auto-stop (6 Dec)", f("cost/2_warehouse_autostop.txt"))

def code():
    for d in (".metals", ".bloop", ".bsp", ".vscode"): shutil.rmtree(f"{AP}/{d}", ignore_errors=True)
    if os.environ.get("DRY"): v = None
    else: v = VS(AP, 8943, EXCL); v.open("build.sbt", top=1); R["metals"] = v.import_build(1500)
    shotbox(v, "src/main/scala/cloud/Args.scala", "c_log", [("lg_why", "/** One JSON object per event", "{\"ts\":"), ("lg_line", "def line(fields", "\"level\" -> fields.collectFirst")], top=ln(f"{AP}/src/main/scala/cloud/Args.scala", "/** One JSON object per event") - 1)
    shotbox(v, "src/main/scala/obs/StageMetrics.scala", "c_listener", [("sm_sub", "override def onStageSubmitted", "phaseOf.put("), ("sm_done", "override def onStageCompleted", "m.memoryBytesSpilled, m.diskBytesSpilled")], top=ln(f"{AP}/src/main/scala/obs/StageMetrics.scala", "class StageMetrics extends SparkListener") - 1)
    shotbox(v, "src/main/scala/cloud/CloudPipeline.scala", "c_metrics", [("cp_reg", "val metrics = new obs.StageMetrics", None), ("cp_keep", "def keepMetrics(): Unit = {", ".write.mode(\"append\").saveAsTable(s\"${a(\"catalog\")}.ops.stage_metrics\")"), ("cp_fail", "val r = try run(", "throw e }")], top=ln(f"{AP}/src/main/scala/cloud/CloudPipeline.scala", "val metrics = new obs.StageMetrics") - 2)
    shotbox(v, "src/main/scala/obs/Checks.scala", "c_slo", [("sl_slo", "final case class Slo(", "silverTolerance")], top=1)
    shotbox(v, "src/main/scala/obs/Checks.scala", "c_checks", [("ck_q", "def quarantineRate(", "r <= slo.maxQuarantineWarn"), ("ck_drift", "private def drift(", "math.abs(change) <= tol")], top=ln(f"{AP}/src/main/scala/obs/Checks.scala", "def freshness(") - 1)
    shotbox(v, "src/main/scala/obs/Checks.scala", "c_silver", [("ck_silver_why", "/** 1.4.1, after incident 1", "while silver still held"), ("ck_silver", "def silverAgrees(", "math.abs(change) <= slo.silverTolerance")], top=ln(f"{AP}/src/main/scala/obs/Checks.scala", "/** 1.4.1, after incident 1") - 1)
    shotbox(v, "src/main/scala/obs/Monitor.scala", "c_monitor", [("mn_write", "df.write.mode(\"append\").saveAsTable(s\"$cat.ops.health\")", "df.filter(col(\"status\")"), ("mn_fail", "val critical = checks.filter", "critical.map(c =>")], top=ln(f"{AP}/src/main/scala/obs/Monitor.scala", "def main(") - 1)
    shotbox(v, "databricks.yml", "c_daily", [("dy_monitor", "- task_key: monitor              # Chapter 29", "run_if: ALL_DONE               # run even"), ("dy_health", "timeout_seconds: 3600", "rules: [{metric: RUN_DURATION_SECONDS"), ("dy_param", "- {name: day, default:", None)], top=ln(f"{AP}/databricks.yml", "- task_key: monitor              # Chapter 29") - 1)
    shotbox(v, "databricks.yml", "c_retry", [("dy_retry", "max_retries: 1", "retry_on_timeout: false"), ("dy_dayparam", "--day={{job.parameters.day}}", None)], top=ln(f"{AP}/databricks.yml", "      tasks:\n") if False else ln(f"{AP}/databricks.yml", "- task_key: load") - 1)
    shotbox(v, "runbooks/data-quality-alert.md", "c_runbook", [("rb_contain", "1. **Contain.**", None), ("rb_recover", "4. **Recover the data.**", "3. Land the corrected file")], top=1)
    if v: v.close()

if __name__ == "__main__":
    if os.path.exists(f"{OUT}/boxes.json"): B = json.load(open(f"{OUT}/boxes.json"))
    if os.path.exists(f"{OUT}/runs.json"): R = json.load(open(f"{OUT}/runs.json"))
    for f in os.environ.get("ONLY", "recorded,local,cloud,code").split(","): globals()[f](); dump()
