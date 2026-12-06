from common import *

SX = "Exercises"; SS = "Summary"

SCENES = [
{"type": "cards", "section": SX, "title": "Guided exercises", "cols": 2,
 "cards": [{"head": "Guided 1 · Build an artifact (done together)", "body": "Run every test, package the versioned JAR, check what's inside.", "color": "blue"},
           {"head": "Guided 2 · The job as a bundle (done together)", "body": "Read the targets; validate; plan as an environment's own identity.", "color": "green"},
           {"head": "Guided 3 · An environment as code (done together)", "body": "Plan, apply and re-plan QA with OpenTofu; state in our storage.", "color": "orange"},
           {"head": "Guided 4 · Ship it (done together)", "body": "Push, watch dev and QA; release a tag; approve; check; roll back.", "color": "purple"}],
 "steps": [
  {"say": "Time to practise. Four guided exercises, done together in this chapter: build an artifact; the job as a bundle; an environment as code; and ship it, from a push to an approved release and a rollback. The exercises file lists every step with what we got.", "show": ["c1", "c2", "c3", "c4"]},
 ]},
{"type": "cards", "section": SX, "title": "Independent exercises", "cols": 3,
 "cards": [{"head": "A · One more check", "body": "Add a deployment check: the run used the Spark version build.sbt compiles against.", "color": "blue"},
           {"head": "B · Grow the environment", "body": "Add a share schema to the OpenTofu file; read the plan. Don't apply.", "color": "green"},
           {"head": "C · Release notes", "body": "List what changed since the last release tag, from Git alone.", "color": "orange"}],
 "steps": [
  {"say": "Three independent exercises. A: one more deployment check: did the run use the Spark version that build dot sbt compiles against? B: grow the environment: add a share schema to the OpenTofu file and read the plan, without applying it.", "show": ["c1", "c2"]},
  {"say": "And C: release notes: list everything that changed since the last release, from Git alone. Pause here and try them. The solutions follow.", "show": ["c3"]},
 ]},
term(SX, "Solution A: the Spark version check", "sol_a", [
  {"say": "Solution A. The check reads the version from build dot sbt, and the version each run recorded in its run log, and compares them. Production's release run used four point one point zero, exactly what we compile against. Added to the deployment checks, a runtime change on the cluster would stop a release instead of surprising us later.", "show": ["l1"]},
 ], width=124),
term(SX, "Solution B: one schema more", "sol_b", [
  {"say": "Solution B. One line in the schemas map, and the plan shows exactly one resource to add: the share schema in QA, with its comment. Nothing else changes. Reading a plan before applying it is the habit that matters most with infrastructure as code. We didn't apply it.", "show": ["l1"]},
 ], width=124),
term(SX, "Solution C: what changed since v1.2.0", "sol_c", [
  {"say": "Solution C. Git log from the last release tag to now, limited to the platform's code and workflow: version one point three point zero, and its revert. Release notes start here; a human then writes what each change means for users.", "show": ["l1"]},
 ], label=LOCLAB.replace("sbt · Spark 4.1.0 (local) · Scala 2.13.16 · Java 21", "git"), width=124),
qz(1, "What is 'continuous delivery' in this chapter?", ["deploying to prod on every commit", "every commit that passes is deployed to dev and QA, so main is always releasable", "a nightly build", "deploying by hand, carefully"], 1,
   "Always releasable.", "Question one. What does continuous delivery mean in this chapter?", "B: every commit that passes is deployed to dev and QA, run and checked. Production still needs a release and an approval.", total=8),
qz(2, "Why is the JAR built once and the same file deployed everywhere?", ["it's faster", "what you tested must be exactly what you release", "GitHub requires it", "the bundle can't build"], 1,
   "Build once, deploy many.", "Question two. Why is the JAR built once, and the same file deployed to every environment?", "B: rebuilding for production would release something that was never tested.", total=8),
qz(3, "What does 'tofu plan' (or 'terraform plan') do?", ["creates the resources", "shows what would change between the files and reality, changing nothing", "deletes the state", "formats the code"], 1,
   "Look before you apply.", "Question three. What does a plan do in infrastructure as code?", "B: it compares the configuration with what exists and lists the changes, without making any.", total=8),
qz(4, "Our CI identity couldn't create clusters. What did we do?", ["made it a workspace admin", "gave it allow-cluster-create", "a cluster policy: it may create one fixed kind of cluster, ≤ 2 DBU/h", "ran jobs on an all-purpose cluster"], 2,
   "Least privilege, for machines too.", "Question four. The CI identity wasn't allowed to create clusters. What did we do?", "C: a cluster policy, which lets it create exactly one shape of job cluster and nothing else.", total=8),
qz(5, "Where is the production Databricks secret stored?", ["in databricks.yml", "in the repository, encrypted", "in GitHub's 'prod' environment, released only after approval", "in local.env"], 2,
   "Secrets near the gate.", "Question five. Where does the production secret live?", "C: as an environment secret in GitHub's prod environment, which requires a reviewer's approval before any job can use it.", total=8),
qz(6, "The first CI deploy to dev showed failure, but the job run succeeded. Why?", ["the tests failed", "a failing log copy in the exit trap became the script's exit code", "the cluster policy", "GitHub was down"], 1,
   "Housekeeping must not change the verdict.", "Question six. The first CI deployment showed a failure, although the job run succeeded. Why?", "B: under set minus e, the failing log copy in the exit trap became the exit code. Now the trap always exits with the deployment's own result.", total=8),
qz(7, "Release v1.2.0 was first rejected for prod. Why?", ["the tests failed", "the environment's v* rule was a branch rule, not a tag rule", "no approval", "wrong version in build.sbt"], 1,
   "The gate did its job.", "Question seven. The first release was rejected for production. Why?", "B: the prod environment's v star rule had been added as a branch rule, so the tag wasn't allowed. Fixed as a tag rule.", total=8),
qz(8, "How did we roll dev and QA back from 1.3.0 to 1.2.0?", ["edited the jobs by hand", "git revert, push; CI rebuilt 1.2.0 and redeployed with every check", "deleted the catalogs", "restored a backup"], 1,
   "A rollback is just a deployment.", "Question eight. How were dev and QA rolled back to one point two point zero?", "B: the change was reverted in Git and pushed, and CI rebuilt and redeployed one point two point zero through every check.", total=8),
{"type": "bullets", "section": SS, "title": "Summary", "numbered": False,
 "items": ["CI builds and tests every change; CD deploys what passes to dev and QA", "Releases are tags; production runs only tagged, approved commits",
           "Build the artifact once; deploy the same file everywhere", "Describe jobs as a bundle; environments differ only in variables",
           "Create infrastructure as code: plan, apply, shared state", "CI identities get least privilege: own folder, a cluster policy, no ownership",
           "Check every deployment against a known answer", "Roll back by redeploying a release: revert, or run from a tag"],
 "steps": [
  {"say": "To sum up. Continuous integration builds and tests every change; continuous delivery deploys what passes to dev and QA. Releases are tags, and production runs only tagged commits that a person approved.", "show": ["i1", "i2"]},
  {"say": "Build the artifact once and deploy that same file everywhere. Describe jobs as a bundle, where environments differ only in variables. Create infrastructure as code, with a plan, an apply, and shared state.", "show": ["i3", "i4", "i5"]},
  {"say": "Give CI identities least privilege, like people. Check every deployment against a known answer. And roll back by redeploying a release, which is just another deployment.", "show": ["i6", "i7", "i8"]},
 ]},
{"type": "statement", "section": SS, "title": "Next: Chapter 29",
 "text": "Observability, reliability, cost and production operations: monitoring the platform, alerting, incidents, and what it really costs, from Azure's bill.",
 "sub": "Same subscription, same workspace: measured from real runs and the real bill, and always labelled.",
 "steps": [
  {"say": "That's Chapter Twenty Eight. Next, Chapter Twenty Nine: data observability, reliability, cost, and production operations. Monitoring the platform's health and data quality, alerting, handling incidents, and what the platform really costs, read from Azure's bill, including why cluster start up dominates our short runs. Thank you for watching. See you in Chapter Twenty Nine.", "show": ["s", "sub"]},
 ]},
]
