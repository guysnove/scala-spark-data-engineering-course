# Chapter 27: real runs against the course's Azure subscription and Databricks workspace, plus VS Code screenshots.
# Paid job runs are NOT re-run here: their real records were pulled back from Databricks (../recorded/: Jobs API task
# timings and the driver logs Databricks delivered to the log volumes). Everything cheap runs live: listings, SQL on the
# warehouse, the idempotent setup scripts, the local build and tests.
import os, sys, json, subprocess, shutil, time, re, glob
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(HERE, "shots"); os.makedirs(OUT, exist_ok=True)
REPO = os.path.abspath(os.path.join(HERE, "..", "..", "..")); sys.path.insert(0, os.path.join(REPO, "video-assets", "engine")); from vscode import VS
CODE = os.path.join(HERE, "..", "code", "claims-governance"); OPS = os.path.join(CODE, "ops"); REC = os.path.join(HERE, "..", "recorded")
WS = "/home/claude/work/ws27"; AP = f"{WS}/claims-governance"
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
def named(t):                                   # application ids -> role names, for readability (the mapping is ops/roles.txt)
    for app, role in ROLES.items(): t = re.sub(re.escape(app[:13]) + r"[0-9a-f-]*", role, t)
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

def infra():
    sh("roles", "bash infra/35-roles.sh", show="infra/35-roles.sh")
    sh("kv", "bash infra/45-key-vault.sh", show="infra/45-key-vault.sh")
    sh("audit_setup", "bash infra/46-audit-logs.sh", show="infra/46-audit-logs.sh")
    sh("retention", "bash infra/47-retention.sh", show="infra/47-retention.sh")
    sh("encryption", "az storage account show -n stscalacourse1a4668 --query '{account:name, httpsOnly:enableHttpsTrafficOnly, minTls:minimumTlsVersion, keySource:encryption.keySource, blob:encryption.services.blob.enabled, file:encryption.services.file.enabled, infrastructureEncryption:encryption.requireInfrastructureEncryption}' -o json && "
                     "echo 'database claims:'; az sql db tde show -g $AZURE_RESOURCE_GROUP -s sql-scala-course-1a4668-centralus -d claims --query '{transparentDataEncryption:state}' -o json && "
                     "az sql server show -g $AZURE_RESOURCE_GROUP -n sql-scala-course-1a4668-centralus --query '{sqlServer:name, minimalTlsVersion:minimalTlsVersion}' -o json",
       show="az storage account show -n stscalacourse1a4668 (encryption); az sql db tde show -d claims; az sql server show (TLS)")

def local():
    shutil.rmtree(WS, ignore_errors=True); shutil.copytree(os.path.join(HERE, "..", "code"), WS, ignore=shutil.ignore_patterns("target", ".bloop", ".metals", ".bsp", ".vscode", "data", ".azure", "local.env", "sql.env", "__pycache__", ".secrets"))
    shutil.copy(f"{OPS}/roles.txt", f"{AP}/ops/roles.txt")
    sh("tests", f"{SBT} 'testOnly gov.*' </dev/null 2>&1 | {TESTS}", cwd=AP, show="sbt \"testOnly gov.*\"     # the governance tests")
    sh("render", f"{SBT} -error 'runMain gov.Render claims_prod prod ops/roles.txt' </dev/null 2>/dev/null | grep -E '^(CREATE|ALTER|COMMENT|GRANT) ' > /tmp/render27.sql; "
                 "echo \"$(wc -l < /tmp/render27.sql) statements\"; awk '{print substr($0, 1, 118)}' /tmp/render27.sql | grep -nE 'FUNCTION claims_prod.gov.mask_phone|COMMENT ON TABLE claims_prod.silver.members|ALTER COLUMN phone SET TAGS|ADD CONSTRAINT amount|ALTER COLUMN phone SET MASK|SET ROW FILTER|share TO'",
       cwd=AP, show="sbt \"runMain gov.Render claims_prod prod ops/roles.txt\"   # a few of the statements")
    R["sh"]["render"]["out"] = named(R["sh"]["render"]["out"])
    sol = "/home/claude/work/sol27"; shutil.rmtree(sol, ignore_errors=True); shutil.copytree(AP, sol, ignore=shutil.ignore_patterns("target"))
    S = os.path.join(HERE, "..", "code", "solutions"); shutil.copy(f"{S}/Detect.scala", f"{sol}/src/main/scala/gov/"); shutil.copy(f"{S}/MbiSpec.scala", f"{sol}/src/test/scala/gov/")
    sh("sol_b", f"{SBT} 'testOnly gov.MbiSpec gov.DetectSpec' </dev/null 2>&1 | {TESTS}", cwd=sol, show="sbt \"testOnly gov.MbiSpec gov.DetectSpec\"   # with the solution files")

def apply():
    sh("apply", "bash infra/40-governance.sh prod 2>&1 | grep -vE '^Picked up'", show="infra/40-governance.sh prod     # run again: every statement is idempotent")
    o = R["sh"]["apply"]["out"].split("\n"); R["sh"]["apply"]["out"] = named("\n".join(o[:8] + ["  …"] + o[-7:]))

def owner():
    q("grants", "SHOW GRANTS ON SCHEMA claims_prod.share")
    q("grants_cat", "SHOW GRANTS ON CATALOG claims_prod")
    q("table_tags", "SELECT schema_name, table_name, tag_name, tag_value FROM claims_prod.information_schema.table_tags WHERE tag_name IN ('classification', 'steward', 'retention') ORDER BY schema_name, table_name, tag_name")
    q("col_tags", "SELECT schema_name, table_name, column_name, tag_name, tag_value FROM claims_prod.information_schema.column_tags ORDER BY schema_name, table_name, column_name, tag_name")
    q("describe", "DESCRIBE TABLE claims_prod.silver.members", cols="col_name,data_type,comment")
    R["sh"]["describe"]["out"] = "\n".join(l for l in R["sh"]["describe"]["out"].split("\n") if not l.startswith("#") and not l.startswith("("))
    q("constraints", "SHOW TBLPROPERTIES claims_prod.silver.claims", cols="key,value")
    R["sh"]["constraints"]["out"] = "\n".join(l for l in R["sh"]["constraints"]["out"].split("\n") if l.startswith(("key", "---", "delta.constraints")))
    q("owner_members", "SELECT member_id, first_name, last_name, birth_date, zip, phone, email, plan FROM claims_prod.silver.members ORDER BY member_id LIMIT 3")
    q("deid_sample", "SELECT member_key, month, claims, paid FROM claims_prod.share.member_month_deid ORDER BY member_key, month LIMIT 5")
    q("owner_count", "SELECT count(*) AS members, count_if(restricted) AS restricted FROM claims_prod.silver.members")
    S = os.path.join(HERE, "..", "code", "solutions", "queries.sql")
    body = "\n".join(l for l in open(S) if not l.startswith("--")); st = [x.strip() for x in body.split(";") if x.strip()]
    q("sol_a", " ".join(st[0].split())); q("sol_c", " ".join(st[1].split()))

def roles():
    q("eng_members", "SELECT member_id, first_name, last_name, birth_date, zip, phone, email, plan FROM claims_prod.silver.members ORDER BY member_id LIMIT 3", as_="claims-engineer")
    q("eng_count", "SELECT count(*) AS members, count_if(restricted) AS restricted FROM claims_prod.silver.members", as_="claims-engineer")
    q("eng_write_dev", "INSERT INTO claims_dev.silver.claims (claim_id, version, member_id, service_date, amount, status, updated_at, source_file) VALUES ('C-TEST', 1, 'M00001', DATE'2026-11-01', -5.00, 'PAID', current_timestamp(), 'manual')", as_="claims-engineer")
    q("eng_delete_prod", "DELETE FROM claims_prod.silver.claims WHERE claim_id = 'C00000001'", as_="claims-engineer")
    q("an_deid", "SELECT count(*) FROM claims_prod.share.member_month_deid", as_="claims-analyst")
    q("an_cells", "SELECT month, paid_band, members, paid, suppressed FROM claims_prod.share.paid_by_month ORDER BY month, paid_band", as_="claims-analyst")
    q("an_gold", "SELECT count(*) FROM claims_prod.gold.member_month", as_="claims-analyst")
    q("an_members", "SELECT count(*) FROM claims_prod.silver.members", as_="claims-analyst")
    q("au_tables", "SHOW TABLES IN claims_prod.silver", as_="claims-auditor")
    q("au_data", "SELECT count(*) FROM claims_prod.silver.claims", as_="claims-auditor")
    q("au_scan", "SELECT run_id, verdict, count(*) AS columns FROM claims_prod.ops.classification_scan WHERE detected <> '' GROUP BY run_id, verdict ORDER BY run_id", as_="claims-auditor")
    sh("an_secret", "bash ops/as.sh claims-analyst secrets list-scopes; bash ops/as.sh claims-analyst secrets get-secret claims-kv pseudo-key",
       show="as.sh claims-analyst secrets list-scopes; as.sh claims-analyst secrets get-secret claims-kv pseudo-key")
    refresh_mask(); o = named(clean(R["sh"]["an_secret"]["out"]))
    R["sh"]["an_secret"]["out"] = o.split("\n\nHost:")[0].rstrip()

def lineage():
    sh("lineage", "python3 ops/lineage.py claims_prod.gold.member_month", show="python3 ops/lineage.py claims_prod.gold.member_month")
    sh("lineage_col", "python3 ops/lineage.py claims_prod.share.paid_by_month paid; python3 ops/lineage.py claims_prod.gold.member_month paid",
       show="python3 ops/lineage.py claims_prod.share.paid_by_month paid; … gold.member_month paid")

def audit():
    sh("audit", "python3 ops/audit.py --who claims-analyst,claims-engineer,claims-auditor --denied | cut -c1-190", show="python3 ops/audit.py --who claims-analyst,claims-engineer,claims-auditor --denied")

def recorded():
    for f in ("grants_catalog", "tags", "analyst_gold", "engineer_silver"):
        t = open(f"{REC}/before/{f}.txt").read().split("\n", 1); rec("before_" + f, t[0][2:], named(t[1]))
    for i, f in enumerate(("1_test_fails", "2_test_passes", "3_drift", "4_fix")):
        t = open(f"{REC}/review/{f}.txt").read().split("\n", 1); rec("review" + str(i + 1), t[0][2:], t[1])
    runs = json.load(open(f"{REC}/runs/925861379625278.json"))
    table = [f"run {runs['run_id']}  claims-governance-prod", "task           start (UTC-5)        setup    run  result"]
    table += [f"{t['task']:14} {t['start']}  {t['setup_s']:4d} s {t['run_s']:4d} s  {t['result']}" for t in runs["tasks"]]
    rec("gov_runs", "databricks jobs get-run 925861379625278 --include-history   # the run, then its repair", "\n".join(table))
    T = {t["task"] + ("_repair" if i == 3 else ""): t for i, t in enumerate(runs["tasks"])}
    rec("members_log", "task make_members: driver output", T["make_members"]["logs"].strip())
    rec("deid_log", "task deidentify: driver output", T["deidentify"]["logs"].strip())
    rec("scan1", "task scan (first run): error and driver output", "ERROR: " + T["scan"]["error"].strip()[:300] + "\n" + "\n".join(l for l in T["scan"]["logs"].split("\n") if '"members.' in l or "silver.members" in l or "scan_done" in l))
    rec("scan2", "task scan (repair run, after the policy was applied): driver output", "\n".join(l for l in T["scan_repair"]["logs"].split("\n") if "silver.members" in l or "scan_done" in l))
    rec("remote", "grep remoteFilteringId …/1205-062204-wou9p70b/driver/log4j-active.log   # the repair run's driver",
        "\n".join(open(f"{REC}/scan_repair_remote_filtering.txt").read().split("\n")[:4]) + "\n…  (11 lines)")

def code():
    for d in (".metals", ".bloop", ".bsp", ".vscode"): shutil.rmtree(f"{AP}/{d}", ignore_errors=True)
    if os.environ.get("DRY"): v = None
    else: v = VS(AP, 8941, EXCL); v.open("build.sbt", top=1); R["metals"] = v.import_build(1500)
    G = "src/main/scala/gov"
    shotbox(v, f"{G}/Policy.scala", "c_levels", [("pl_levels", "sealed abstract class Level", "case object Restricted"), ("pl_col", "final case class Col(", None), ("pl_table", "final case class Table(", "cols: Seq[Col], rowFilter")], top=4)
    shotbox(v, f"{G}/Policy.scala", "c_members", [("pl_members", "Table(\"silver.members\"", "rowFilter = Some(\"hide_restricted_members\""), ("pl_claims_checks", "checks = Seq(\"amount_not_negative\"", None)])
    shotbox(v, f"{G}/Policy.scala", "c_roles_pol", [("pl_roles", "val roles = Seq(", "Role(\"claims-auditor\"")])
    shotbox(v, f"{G}/Policy.scala", "c_access", [("pl_access", "val access = Map(", "Access(\"claims-auditor\", Seq(\"ops.*\"), browse = true)))")])
    shotbox(v, f"{G}/Policy.scala", "c_rules", [("ru_direct", "val directUnmasked = for {", "yield s\"${t.name}.${c.name}: direct identifier without a mask\""), ("ru_analyst", "val analystLeaks = for {", "yield s\"$env: claims-analyst can read"), ("ru_prod", "val prodWrites", None), ("ru_masks", "val masksAndChecks", None)])
    shotbox(v, f"{G}/Sql.scala", "c_masks", [("sq_owner", "val owner = s\"current_user() =", None), ("sq_phone", "mask_phone(v STRING)", None), ("sq_filter", "hide_restricted_members(restricted BOOLEAN)", None)], top=6)
    shotbox(v, f"{G}/Sql.scala", "c_grants", [("sq_grants", "def grants(cat: String", "a.modify.map"), ("sq_quality", "def quality(cat: String", "t.checks.flatMap")])
    shotbox(v, f"{G}/Detect.scala", "c_detect", [("de_patterns", "private val patterns", "\"ssn\""), ("de_classify", "def classify(column: String", "byValue.orElse")])
    shotbox(v, f"{G}/Detect.scala", "c_pseudo", [("ps_hmac", "object Pseudonym {", "mac.doFinal"), ("ps_cell", "val MinCell = 11", None)], top=34)
    shotbox(v, f"{G}/GovJobs.scala", "c_scanner", [("sc_tags", "val tagged = spark.sql(", ".as[(String, String, String)]"), ("sc_sample", "val found = for (t <- tables", "Detect.verdict"), ("sc_fail", "if (gaps.nonEmpty) throw", None)])
    shotbox(v, f"{G}/GovJobs.scala", "c_deid", [("di_key", "val key = spark.conf.get(\"spark.claims.pseudo.key\")", "val pseudo = udf"), ("di_share", "gold.select(pseudo(col(\"member_id\"))", None), ("di_cells", "cells.withColumn(\"suppressed\"", ".withColumn(\"paid\", when(col(\"suppressed\")")])
    shotbox(v, "infra/35-roles.sh", "c_roles", [("ro_why", "# Chapter 27, step 1", "# registers it in the account"), ("ro_create", "databricks service-principals create", None), ("ro_entitle", "\"entitlements\"", None)], top=1)
    shotbox(v, "ops/sql_as.sh", "c_sql_as", [("sa_secret", "credentials/secrets", "chmod 600"), ("sa_run", "DATABRICKS_AUTH_TYPE=oauth-m2m", None)], top=1)
    shotbox(v, "jobs/render.py", "c_job", [("jb_tasks", "if env == \"governance\":", "task(\"scan\""), ("jb_kv", "\"spark.claims.pseudo.key\"", None)])
    if v: v.close()

if __name__ == "__main__":
    if os.path.exists(f"{OUT}/boxes.json"): B = json.load(open(f"{OUT}/boxes.json"))
    if os.path.exists(f"{OUT}/runs.json"): R = json.load(open(f"{OUT}/runs.json"))
    for f in os.environ.get("ONLY", "recorded,infra,local,apply,owner,roles,lineage,audit,code").split(","): globals()[f](); dump()
