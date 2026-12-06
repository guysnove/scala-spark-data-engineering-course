# Chapter 28: real runs against the course's Azure subscription and Databricks workspace, plus VS Code screenshots.
# Paid job runs are NOT re-run here: their real records were pulled back from Databricks (../recorded/: Jobs API task
# timings and the driver logs Databricks delivered to the log volumes). Everything cheap runs live: listings, SQL on the
# warehouse, the idempotent setup scripts, the local build and tests.
import os, sys, json, subprocess, shutil, time, re, glob
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(HERE, "shots"); os.makedirs(OUT, exist_ok=True)
REPO = os.path.abspath(os.path.join(HERE, "..", "..", "..")); sys.path.insert(0, os.path.join(REPO, "video-assets", "engine")); from vscode import VS
CODE = os.path.join(HERE, "..", "code", "claims-platform"); OPS = os.path.join(CODE, "ops"); REC = os.path.join(HERE, "..", "recorded")
WS = "/home/claude/work/ws28"; AP = f"{WS}/claims-platform"; REPO_ROOT = os.path.abspath(os.path.join(HERE, "..", "..", ".."))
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
    shutil.rmtree(WS, ignore_errors=True); shutil.copytree(os.path.join(HERE, "..", "code"), WS, ignore=shutil.ignore_patterns("target", ".bloop", ".metals", ".bsp", ".vscode", "data", ".azure", "local.env", "sql.env", "__pycache__", ".secrets", ".terraform"))
    os.makedirs(f"{AP}/.github/workflows", exist_ok=True); shutil.copy(f"{REPO_ROOT}/.github/workflows/claims-platform.yml", f"{AP}/.github/workflows/")   # for the editor screenshots
    sh("git_log", "git log --oneline --decorate -9 -- part-05-production/chapter-28/code .github/workflows | sed -E 's/, origin\\/[a-z-]+//; s/origin\\/HEAD -> //'; echo; echo 'tags on GitHub:'; git ls-remote --tags origin | sed -E 's#.*refs/tags/##' | grep -v '\\^{}'",
       cwd=REPO_ROOT, show="git log --oneline --decorate -9 -- part-05-production/chapter-28/code .github/workflows; git ls-remote --tags origin")
    sh("tests", f"{SBT} test </dev/null 2>&1 | grep -E '^\\[info\\] Tests:|^\\[info\\] [A-Za-z]+Spec:' | sed -E 's/^\\[info\\] //' | paste -sd ' ' | sed 's/: /:/g; s/Spec:/Spec  /g' | fold -s -w 110; echo",
       cwd=AP, show="sbt test     # every suite: transforms, contracts, governance policy, tools")
    sh("package", f"{SBT} package </dev/null 2>&1 | tail -n 1 | sed -E 's/, completed .*//'; ls -l target/*.jar | awk '{{print $5, $9}}'; "
                  "echo \"classes: $(jar tf target/claims-platform-*.jar | grep -c '\\.class$')   org/apache/spark: $(jar tf target/claims-platform-*.jar | grep -c '^org/apache/spark' || true)\"; "
                  "jar tf target/claims-platform-*.jar | grep -E '^[a-z]+/$'",
       cwd=AP, show="sbt package; ls -l target/*.jar; jar tf target/claims-platform-1.2.0.jar")
    sh("deps", f"{SBT} 'show libraryDependencies' </dev/null 2>/dev/null | grep -E 'spark-sql|scalatest|scala-library' | sed -E 's/^\\[info\\] +\\* //'",
       cwd=AP, show="sbt \"show libraryDependencies\"")

def cloud():
    sh("validate", "databricks bundle validate -t prod --var version=1.2.0 2>&1 | grep -v Warning", show="databricks bundle validate -t prod --var version=1.2.0")
    sh("plan_prod", "databricks --version; bash ops/as.sh claims-pipeline@prod bundle plan -t prod --var version=1.2.0; echo; echo '# what exactly would change:'; "
                    "bash ops/as.sh claims-pipeline@prod bundle plan -t prod --var version=1.2.0 -o json | jq -r '.. | objects | select(has(\"changes\")) | .changes | to_entries[] | select(.value.action != \"skip\") | \"\\(.value.action)  \\(.key)   (in Databricks: \\(.value.remote))\"'",
       show="as.sh claims-pipeline@prod bundle plan -t prod --var version=1.2.0     # as the prod CI identity")
    refresh_mask()
    for k in ("plan_prod",): R["sh"][k]["out"] = named(clean(R["sh"][k]["out"]))
    sh("versions", "cd /tmp; for e in dev qa prod; do databricks jobs list --name claims-platform-$e -o json | jq -r '.[0].job_id' | xargs -I{} databricks jobs get {} -o json | "
                   "jq -r '[.settings.name, .settings.tags.version, .settings.run_as.service_principal_name, (.settings.tasks[0].libraries[0].jar | split(\"/\") | .[0:5] | join(\"/\"))] | @tsv'; done | "
                   "(printf 'job\\tversion\\truns as\\tJAR from\\n---\\t-------\\t-------\\t--------\\n'; cat) | expand -t 24,34,72",
       show="databricks jobs get … (claims-platform-dev, -qa, -prod)   # what each environment runs")
    R["sh"]["versions"]["out"] = named(R["sh"]["versions"]["out"])
    sh("tofu_plan", "cd infra/tofu && export ARM_SUBSCRIPTION_ID=$AZURE_SUBSCRIPTION_ID && /home/claude/tofu/tofu init -no-color -backend-config=key=claims-qa.tfstate >/dev/null && /home/claude/tofu/tofu plan -no-color -var env=qa 2>&1 | grep -E 'Refreshing|Reading|No changes|Plan:|matches'",
       show="tofu plan -var env=qa     # infrastructure as code, run again today")
    sh("policy", "bash infra/55-cluster-policy.sh", show="infra/55-cluster-policy.sh")
    sh("deploylogs", "cd /tmp; for e in dev qa prod; do databricks fs ls dbfs:/Volumes/claims_$e/ops/logs/deployments/ | sed \"s#^#claims_$e/ops/logs/deployments/#\"; done", show="databricks fs ls /Volumes/claims_{dev,qa,prod}/ops/logs/deployments/")
    sh("check_prod", "bash ops/validate_deploy.sh prod 1.2.0 95514407755333", show="ops/validate_deploy.sh prod 1.2.0 95514407755333     # the production run, checked again today")

def recorded():
    def f(p): return open(f"{REC}/{p}").read().rstrip()
    rec("rehearse1", "ops/ci_deploy.sh dev 1.2.0   # rehearsal as claims-cicd-nonprod (5 Dec): the job run's state", f("rehearsal/1_dev_no_cluster_permission.txt"))
    L = f("rehearsal/2_dev_with_policy.log").split("\n")
    rec("rehearse2", "ops/ci_deploy.sh dev 1.2.0   # rehearsal again, with the cluster policy (5 Dec)", "\n".join(l for l in L if not l.startswith("::") and "Warning" not in l and "at sync" not in l and "in databricks.yml" not in l and l.strip())[:3000])
    rec("tofu1", "tofu plan -var env=qa -out qa.tfplan   (5 Dec)", "\n".join(l for l in f("tofu/1_plan.txt").split("\n")[1:] if re.search(r"will be created|Plan:|# databricks|catalog|storage_root|^\s+\+ (name|comment) ", l))[:2500])
    rec("tofu2", "tofu apply qa.tfplan   (5 Dec)", "\n".join(l for l in f("tofu/2_apply.txt").split("\n") if "Creation complete" in l or "Apply complete" in l))
    rec("ci1", "GitHub check runs for commit e7f32ad (first push of the workflow)", f("ci/1_first_push_e7f32ad.txt"))
    rec("ci_event0", "what happened", f("events/0_first_ci_run_reported_failure.txt"))
    rec("ci2", "GitHub check runs for commit 37a9fba (the fix)", f("ci/2_second_push_37a9fba.txt"))
    dev = [x for x in sorted(os.listdir(f"{REC}/deployments")) if x.startswith("dev-") and "v1.2.0" in x][0]
    rec("devlog", f"databricks fs cat /Volumes/claims_dev/ops/logs/deployments/{dev[4:]}", "\n".join(l for l in f(f"deployments/{dev}").split("\n") if not l.startswith("::") and l.strip()))
    rec("ev_secret", "6 Dec, Databricks: generating the CI identities' secrets", f("events/1_secret_generation_refused.txt"))
    rec("ev_reject", "6 Dec, GitHub: the first release", f("events/2_release_rejected_by_environment_rule.txt"))
    prod = [x for x in sorted(os.listdir(f"{REC}/deployments")) if x.startswith("prod-")][0]
    rec("prodlog", f"databricks fs cat /Volumes/claims_prod/ops/logs/deployments/{prod[5:]}", "\n".join(l for l in f(f"deployments/{prod}").split("\n") if not l.startswith("::") and l.strip()))
    r = json.load(open(f"{REC}/runs/95514407755333.json"))
    rec("prodrun", "python3 ops/record_run.py 95514407755333 recorded/runs   # the production run, as the Jobs API recorded it",
        "\n".join([f"run {r['run_id']}  {r['job']}  {r['start']} -> {r['end'][11:]}  {r['result']}", "task     setup    run  result"] +
                  [f"{t['task']:8} {t['setup_s']:4d} s {t['run_s']:4d} s  {t['result']}" for t in r["tasks"]]))

def code():
    for d in (".metals", ".bloop", ".bsp", ".vscode"): shutil.rmtree(f"{AP}/{d}", ignore_errors=True)
    if os.environ.get("DRY"): v = None
    else: v = VS(AP, 8942, EXCL); v.open("build.sbt", top=1); R["metals"] = v.import_build(1500)
    W = ".github/workflows/claims-platform.yml"
    shotbox(v, W, "c_wf_triggers", [("wf_what", "#   every pull request:", "#   manual run (any ref)"), ("wf_on", "on:", "default: qa"), ("wf_perm", "permissions:", "cancel-in-progress: false")], top=1)
    shotbox(v, W, "c_wf_build", [("wf_pin", "uses: actions/checkout@", "uses: sbt/setup-sbt@"), ("wf_version", "- name: Version (from build.sbt)", "does not match build.sbt version"), ("wf_test", "- name: Test (unit", "run: sbt -batch -Dsbt.color=false test"), ("wf_upload", "uses: actions/upload-artifact@", "if-no-files-found: error")])
    shotbox(v, W, "c_wf_prod", [("wf_prod_if", "if: startsWith(github.ref, 'refs/tags/v')", None), ("wf_prod_env", "environment: prod", None), ("wf_run", "run: bash ops/ci_deploy.sh prod", None)],
            top=ln(f"{AP}/{W}", "  deploy-prod:") - 1)
    shotbox(v, "databricks.yml", "c_bundle_top", [("bd_vars", "  catalog:", "cluster_policy: claims-job-policy"), ("bd_ws", "root_path: /Workspace/Users/", "artifact_path:")], top=10)
    shotbox(v, "databricks.yml", "c_bundle_job", [("bd_art", "artifacts:", "source: ./target/claims-platform-${var.version}.jar"), ("bd_runas", "run_as:", "service_principal_name: ${var.pipeline_sp}"), ("bd_policy", "policy_id: ${var.cluster_policy_id}", "apply_policy_default_values: true")], top=33)
    shotbox(v, "databricks.yml", "c_bundle_targets", [("bd_targets", "targets:", "root_path: /Workspace/Users/9000130e")], top=ln(f"{AP}/databricks.yml", "targets:") - 14)
    shotbox(v, "ops/ci_deploy.sh", "c_cideploy", [("cd_steps", "echo \"::group::validate", "echo \"::group::deploy\""), ("cd_trap", "keep_log() {", "trap keep_log EXIT"), ("cd_check", "bash ops/validate_deploy.sh", None)], top=1)
    shotbox(v, "ops/validate_deploy.sh", "c_validate", [("vd_why", "# that it produced the known answer", "# 3 days, every row reconciled"), ("vd_checks", "check \"job run result\"", "check \"gold rows after day 3\"")], top=1)
    shotbox(v, "infra/tofu/main.tf", "c_tofu_top", [("tf_why", "# Run with OpenTofu", "# course's network)"), ("tf_backend", "backend \"azurerm\" {", "use_azuread_auth     = true"), ("tf_var", "variable \"env\" {", "error_message")], top=1)
    shotbox(v, "infra/tofu/main.tf", "c_tofu_res", [("tf_catalog", "resource \"databricks_catalog\" \"env\" {", "properties   ="), ("tf_schema", "resource \"databricks_schema\" \"layer\" {", "comment      = each.value"), ("tf_volume", "resource \"databricks_volume\" \"ops\" {", "volume_type  = \"MANAGED\"")],
            top=ln(f"{AP}/infra/tofu/main.tf", "locals {") - 1)
    shotbox(v, "infra/55-cluster-policy.sh", "c_policy", [("cp_why", "# Chapter 28: a cluster policy", "# Runtime 18 LTS"), ("cp_def", "DEF=$(python3 -c", "'dbus_per_hour'"), ("cp_acl", "databricks permissions set cluster-policies", None)], top=1)
    shotbox(v, "ops/env.sh", "c_env", [("en_ci", "# Source this. On the course workstation", "# GitHub environment's secrets"), ("en_local", "if [ -f \"$_d/local.env\" ]; then", "fi")], top=1)
    if v: v.close()

def solutions():
    sh("sol_a", "bash ../solutions/check_spark_version.sh prod 95514407755333", show="solutions/check_spark_version.sh prod 95514407755333")
    sh("sol_b", "rm -rf /tmp/tofu_ex && cp -r infra/tofu /tmp/tofu_ex && cd /tmp/tofu_ex && sed -i 's|    ops    = \"Run logs|    share  = \"De-identified data products for reporting\"\\n    ops    = \"Run logs|' main.tf && "
                "export ARM_SUBSCRIPTION_ID=$AZURE_SUBSCRIPTION_ID && /home/claude/tofu/tofu init -no-color -backend-config=key=claims-qa.tfstate >/dev/null && /home/claude/tofu/tofu plan -lock=false -no-color -var env=qa 2>&1 | grep -E 'will be created|Plan:|\\+ (name|comment|catalog_name) '",
       show="tofu plan -var env=qa     # with share added to the schemas map (a copy of main.tf; not applied)")
    sh("sol_c", "git log --oneline v1.2.0..HEAD -- part-05-production/chapter-28/code .github/workflows", cwd=REPO_ROOT,
       show="git log --oneline v1.2.0..HEAD -- part-05-production/chapter-28/code .github/workflows")

def recorded2():
    rec("rollback", "what happened next (6 Dec)", open(f"{REC}/events/3_rollback_to_1.2.0.txt").read().rstrip())
    rec("ci5", "GitHub check runs for commit 746a80a (the rollback)", open(f"{REC}/ci/5_rollback_746a80a.txt").read().rstrip())

if __name__ == "__main__":
    if os.path.exists(f"{OUT}/boxes.json"): B = json.load(open(f"{OUT}/boxes.json"))
    if os.path.exists(f"{OUT}/runs.json"): R = json.load(open(f"{OUT}/runs.json"))
    for f in os.environ.get("ONLY", "recorded,recorded2,local,cloud,code").split(","): globals()[f](); dump()
