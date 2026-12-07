# Chapter 30: real runs against the course's Azure subscription and Databricks workspace, plus VS Code screenshots.
# The incidents and paid job runs are NOT re-run here: their records were kept while they happened (../recorded/: Jobs API
# runs, ops tables, driver logs, Delta history). Everything cheap runs live: SQL on the warehouse, the cost API, listings,
# the local build, tests and solutions.
import os, sys, json, subprocess, shutil, time, re, glob
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(HERE, "shots"); os.makedirs(OUT, exist_ok=True)
REPO = os.path.abspath(os.path.join(HERE, "..", "..", "..")); sys.path.insert(0, os.path.join(REPO, "video-assets", "engine")); from vscode import VS
CODE = os.path.join(HERE, "..", "code", "claims-platform"); OPS = os.path.join(CODE, "ops"); REC = os.path.join(HERE, "..", "recorded")
WS = "/home/claude/work/ws30"; AP = f"{WS}/claims-platform"; REPO_ROOT = os.path.abspath(os.path.join(HERE, "..", "..", ".."))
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
       cwd=AP, show="sbt test     # 64 tests: Chapters 25-29, plus the capstone's ingestion, history and gold")
    sh("solutions", "JAVA_TOOL_OPTIONS=\"$JAVA_TOOL_OPTIONS -Dstdout.encoding=UTF-8\" bash ../solutions/run.sh 2>&1 | grep -E '^\\[info\\] (- |  \\+|Tests:)' | sed -E 's/^\\[info\\] //'",
       cwd=CODE, show="code/solutions/run.sh     # the three exercise solutions, on a copy of the project")
    sh("platform_tests", f"{SBT} 'testOnly platform.*' </dev/null 2>&1 | {TESTS}", cwd=AP, show="sbt \"testOnly platform.*\"     # the capstone's own tests")

def cloud():
    q("filelog", "SELECT day, file_name, system, status, rows, left(file_sha256, 12) AS sha256, left(reason, 46) AS reason FROM claims_dev.ops.file_log ORDER BY logged_at, file_name")
    q("opsdaily", "SELECT load_day, rows_read, files_loaded, duplicates, rejected, quarantined, quarantine_pct, late_arriving, median_lag_days FROM claims_dev.gold.ops_daily ORDER BY load_day")
    q("planmonth", "SELECT month, plan, claims, paid FROM claims_dev.gold.paid_by_plan_month ORDER BY month, plan")
    q("bronze_sources", "SELECT load_day, source_system, count(*) AS rows, count(DISTINCT source_file) AS files FROM claims_dev.bronze.claims_raw GROUP BY 1, 2 ORDER BY 1, 2")
    sh("versions", "cd /tmp; for e in dev qa prod; do databricks jobs list --name claims-platform-$e -o json | jq -r '.[0].job_id' | xargs -I{} databricks jobs get {} -o json | jq -r '[.settings.name, .settings.tags.version, (.settings.tasks[0].libraries[0].jar | split(\"/\") | .[-1])] | @tsv'; done | (printf 'job\\tversion\\tJAR\\n---\\t-------\\t---\\n'; cat) | expand -t 24,34",
       show="databricks jobs get … (claims-platform-dev, -qa, -prod)     # what each environment runs")
    sh("quota", "az vm list-usage -l eastus2 --query \"[?name.value=='cores' || name.value=='standardDDSv5Family'].{quota:name.localizedValue, used:currentValue, limit:limit}\" -o table", show="az vm list-usage -l eastus2     # the subscription's CPU quota in the region")
    sh("cost_sub", "bash ops/cost.sh 2026-11-01 2026-12-08 sub services", show="ops/cost.sh 2026-11-01 2026-12-08 sub     # the whole subscription, from Azure's bill")
    time.sleep(5)
    sh("cost_daily", "bash ops/cost.sh 2026-12-01 2026-12-08 sub daily", show="ops/cost.sh 2026-12-01 2026-12-08 sub daily     # Azure Databricks, by day")
    sh("idle", "cd /tmp; echo 'clusters:'; databricks clusters list -o json | jq -r '[.[].state] | group_by(.) | map(\"  \\(.[0]): \\(length)\") | .[]'; echo 'SQL warehouse:'; databricks warehouses list -o json | jq -r '.[] | \"  \\(.name)  auto-stop \\(.auto_stop_mins) min  \\(.state)\"'",
       show="databricks clusters list; databricks warehouses list")

def recorded():
    def f(p): return open(f"{REC}/{p}").read().rstrip()
    def part(p, i):                                  # the i-th "$ -- " block of a recorded file, without its heading line
        b = [x for x in f(p).split("$ -- ")[1:]]; return b[i].split("\n", 1)[1].rstrip()
    rec("policy_caught", "sbt \"testOnly gov.PolicySpec\"     # the first build of 2.0.0", f("build/1_policy_caught_member_plans.txt"))
    rec("qa_owners", "sql_as.sh claims-pipeline@qa \"SELECT table, owner FROM claims_qa.information_schema.tables …\"", f("setup/2_qa_owners.txt"))
    T = f("setup/1_70-capstone.txt"); qa = T[T.index("=== qa"):T.index("=== prod")].rstrip().split("\n")
    rec("setup70", "infra/70-capstone.sh qa     # as claims-data-owner (dev and prod: every statement OK)",
        "\n".join(re.sub(r"^-- (\w+ TABLE(?: IF NOT EXISTS)? \S+).*?: ?(OK)?$", r"\1  \2", l) for l in qa if l.strip() and l.strip() != "OK"))
    rec("dev_reset", "dev, reset to the 3-day state before the capstone", f("setup/4_dev_reset.txt")[-900:])
    rec("seed1", "ops/seed_enrollment.sh initial     # the enrollment system's table in Azure SQL", f("setup/5_seed_enrollment_initial.txt"))
    rec("seed2", "ops/seed_enrollment.sh changed     # 2% of members move plan, effective 2026-11-07", f("setup/6_seed_enrollment_changed.txt"))
    rec("ci1", "GitHub check runs for commit c4de5cb (2.0.0)", f("ci/1_push_2.0.0_c4de5cb.txt"))
    rec("ci2", "GitHub check runs for commit 855382f (2.0.1)", f("ci/2_push_2.0.1_855382f.txt"))
    rec("ci3", "GitHub check runs for tag v2.0.1 (the release, approved by the learner)", f("ci/3_release_v2.0.1.txt"))
    rec("prodlog", "databricks fs cat /Volumes/claims_prod/ops/logs/deployments/20261206T235559Z-v2.0.1-github-47717923540-exit0.log",
        "\n".join(l for l in f("ci/4_prod_deployment_log.txt").split("\n") if not l.startswith("  Path") and "Uploading" not in l)[-1800:])
    rec("timeline", "the scenario runs, as kept", f("scenarios/0_timeline.txt"))
    rec("runA", "databricks jobs get-run 185200339744241     # run A: day 2026-11-06, with its two repairs", f("scenarios/1_runA_attempts.txt"))
    rec("runA_err", "databricks jobs get-run-output …     # why the first attempts failed",
        "ingest, attempt 0:  Cluster terminated. Reason: AZURE_QUOTA_EXCEEDED_EXCEPTION. QuotaExceeded: … exceeding approved Total Regional Cores quota.\n"
        "                    Location: eastus2, Current Limit: 4, Current Usage: 4, Additional Required: 4\n"
        "ingest, attempt 1:  SparkKeyProviderException: Failure to initialize configuration for storage account stscalacourse1a4668.dfs.core.windows.net:\n"
        "                    Invalid configuration value detected for fs.azure.account.key   (at org.apache.hadoop.fs.Path.getFileSystem)")
    rec("day6_files", "sql.sh …     # 1. new files: the decisions, and bronze by source", part("scenarios/2_day6_verified.txt", 0) + "\n\n" + part("scenarios/2_day6_verified.txt", 1))
    rec("day6_invalid", "sql.sh \"SELECT … FROM claims_dev.silver.claims_quarantine WHERE claim_id = 'C90000001'\"", part("scenarios/2_day6_verified.txt", 2))
    rec("day6_update", "sql.sh …     # 4. claim C00000123: silver (latest) and silver.claims_history (every version)", part("scenarios/2_day6_verified.txt", 3))
    rec("day6_late", "sql.sh \"SELECT … FROM claims_dev.silver.claims WHERE claim_id = 'C90000002'\"     # 5. care on 15 Aug, sent 6 Nov", part("scenarios/2_day6_verified.txt", 4).split("\nload_day")[0])
    rec("runB", "databricks jobs get-run 644904207597379     # run B: day 2026-11-06 again, after the re-send", f("scenarios/4_runB_attempts.txt"))
    rec("dup", "sql.sh …     # 3. every decision for 2026-11-06, and silver after", f("scenarios/5_duplicate_verified.txt").replace("$ -- 3. ", "-- "))
    rec("runC", "databricks jobs get-run 997105891371250     # run C: day 2026-11-07, the cut-off file", f("scenarios/6_runC_attempts.txt") + "\n\n" + f("scenarios/7_runC_errors.txt"))
    rec("runC2", "databricks jobs repair-run --json '{\"run_id\": 997105891371250, \"rerun_tasks\": [\"enrollment\", \"ingest\"], \"rerun_dependent_tasks\": true, \"job_parameters\": {\"day\": \"2026-11-07\"}}'", f("scenarios/8_runC_repaired.txt"))
    rec("day7", "sql.sh …     # 7. day 7 after the repair: files, checks", part("scenarios/9_day7_verified.txt", 0))
    rec("scd2", "sql.sh …     # history: member plans as SCD type 2", part("scenarios/9_day7_verified.txt", 1) + "\n\n" + part("scenarios/9_day7_verified.txt", 2))
    rec("pit", "sql.sh \"SELECT … FROM claims_dev.gold.paid_by_plan_month WHERE month IN ('2026-08', '2026-11')\"", part("scenarios/9_day7_verified.txt", 3))
    rec("runD", "databricks jobs get-run 973762442170949     # run D: claims-reprocess-dev", f("scenarios/10_runD.txt"))
    L = [json.loads(l) for l in f("scenarios/11_reprocess_log.txt").split("\n")]
    rec("reprocess", "databricks fs cat /Volumes/claims_dev/ops/logs/<cluster>/driver/stdout | grep reprocess     # the job's own checks",
        f"days replayed: {L[0]['days']}\n\n" + "table                                  before                    after                     same\n" +
        "\n".join(f"{x['table']:38} {x['before']:25} {x['after']:25} {x['same']}" for x in L if x["event"] == "reprocess_check") + f"\n\nreplay time: {L[-1]['ms'] / 1000:.0f} s for {L[-1]['days']} days")
    rec("perf", "sbt \"Test/runMain platform.Perf --files=data/landing/claims_2026-11-0[1-5].csv\"     # each pair: same data, one change", f("perf/1_experiments.txt"))
    P = f("perf/2_plans.txt").split("\n")
    rec("plans", "explain(\"formatted\")     # the parse step, before and after", "\n".join(["-- before: Scala UDFs"] + P[12:15] + ["", "-- after: built-in expressions"] + P[29:32]))

def code():
    for d in (".metals", ".bloop", ".bsp", ".vscode"): shutil.rmtree(f"{AP}/{d}", ignore_errors=True)
    if os.environ.get("DRY"): v = None
    else: v = VS(AP, 8944, EXCL); v.open("build.sbt", top=1); R["metals"] = v.import_build(1500)
    P = "src/main/scala/platform"
    shotbox(v, f"{P}/Sources.scala", "c_sources", [("so_why", "/** Chapter 30: every input", "the claims day the file belongs to"), ("so_all", "val all: Seq[Source] = Seq(", "Source(\"portal_json\"")], top=1)
    shotbox(v, f"{P}/FileTracker.scala", "c_arrivals", [("ft_why", "/** Every file in landing that belongs", "hashing and validation run on the executors"), ("ft_spark", "val files = try spark.read.format(\"binaryFile\")", None), ("ft_hash", "sha2(col(\"content\"), 256)", None)], top=ln(f"{AP}/{P}/FileTracker.scala", "object FileTracker {") - 1)
    shotbox(v, f"{P}/FileTracker.scala", "c_validate", [("fv_gz", "val in = if (name.endsWith(\".gz\"))", "while (r.readLine() != null)"), ("fv_header", "else if (format == \"csv\"", "else if (format == \"json\"")], top=ln(f"{AP}/{P}/FileTracker.scala", "/** Checks a file's bytes") - 1)
    shotbox(v, f"{P}/FileTracker.scala", "c_decide", [("fd_rule", "/** The decision for each file.", "is a re-run of that file"), ("fd_dup", "case Some(other) if other != a.name", None), ("fd_batch", "(if (d.status == \"LOADED\")", None)], top=ln(f"{AP}/{P}/FileTracker.scala", "/** The decision for each file.") - 1)
    shotbox(v, f"{P}/Ingest.scala", "c_ingest", [("in_files", "val checked = FileTracker.arrivals", None), ("in_decide", "val decisions = FileTracker.decide", None), ("in_bronze", "raw.write.format(\"delta\").mode(\"overwrite\").option(\"replaceWhere\"", None), ("in_fail", "val rejected = decisions.filter", "if (rejected.nonEmpty)")])
    shotbox(v, "src/main/scala/cloud/CloudPipeline.scala", "c_history", [("hi_merge", "timed(\"history\")", "ON h.claim_id = v.claim_id")], top=ln(f"{AP}/src/main/scala/cloud/CloudPipeline.scala", "timed(\"merge\")") - 1)
    shotbox(v, f"{P}/Enrollment.scala", "c_scd2", [("en_changes", "def changes(current: DataFrame", "when(col(\"c.member_id\").isNull"), ("en_merge", "// type 2: close the open row", "INSERT INTO $dim SELECT")], top=ln(f"{AP}/{P}/Enrollment.scala", "/** What the snapshot changes") - 1)
    shotbox(v, f"{P}/Gold.scala", "c_pit", [("go_pit", "/** Point-in-time join", "claims(\"service_date\").between")], top=ln(f"{AP}/{P}/Gold.scala", "object Gold {") - 1)
    shotbox(v, f"{P}/Gold.scala", "c_reprocess", [("rp_delete", "Seq(\"silver.claims\", \"silver.claims_history\", \"silver.claims_quarantine\").foreach", None), ("rp_replay", "days.foreach(d => cloud.CloudPipeline.run(", None), ("rp_check", "val diff = before.zip(after)", "require(diff.isEmpty")], top=ln(f"{AP}/{P}/Gold.scala", "object Reprocess {") - 1)
    shotbox(v, "databricks.yml", "c_dailyjob", [("dj_param", "- {name: day, default: \"\"}", None), ("dj_secret", "spark.claims.sql.password:", None), ("dj_retry", "- task_key: enrollment", "min_retry_interval_millis: 60000")], top=ln(f"{AP}/databricks.yml", "# Chapter 30: the platform's daily job") - 1)
    shotbox(v, f"{P}/Perf.scala", "c_udf", [("pf_udf", "// the slow version, as it was first written", "val slowDate = udf")], top=ln(f"{AP}/{P}/Perf.scala", "// the slow version") - 3)
    if v: v.close()

if __name__ == "__main__":
    if os.path.exists(f"{OUT}/boxes.json"): B = json.load(open(f"{OUT}/boxes.json"))
    if os.path.exists(f"{OUT}/runs.json"): R = json.load(open(f"{OUT}/runs.json"))
    for f in os.environ.get("ONLY", "recorded,local,cloud,code").split(","): globals()[f](); dump()
