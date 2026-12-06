from common import *

SA = "GitHub Actions"

SCENES = [
vs(SA, "The workflow: when it runs, and what it may do", {"s1": "c_wf_triggers"}, [
  {"say": "The GitHub Actions workflow, in one file in the repository. The comment at the top says what happens when: pull requests are built, tested and validated; pushes to main also deploy to dev and QA; version tags deploy to production; and a manual run can deploy any version anywhere, which is also how you roll back.", "show": ["s1", "b1"]},
  {"say": "The triggers, filtered to this project's folder, so other chapters don't start deployments. A manual trigger with a choice of environment.", "show": ["b2"]},
  {"say": "And two safety settings. Permissions: the workflow's own GitHub token may only read the code. Concurrency: never two deployments at once; a second one waits.", "show": ["b3"]},
 ], {"b1": ("wf_what", "what runs when"), "b2": ("wf_on", "triggers"), "b3": ("wf_perm", "read-only token, one at a time")}),
vs(SA, "The build job", {"s1": "c_wf_build"}, [
  {"say": "The build job. Every action is pinned to an exact commit, not a version tag that its owner could move: a supply chain precaution.", "show": ["s1", "b1"]},
  {"say": "The version comes from build dot sbt, and for a release, the tag must match it: tag v one point two point zero with a build saying one point three point zero would stop right here.", "show": ["b2"]},
  {"say": "Then every test, then the JAR is uploaded as the run's artifact, for the deploy jobs to download.", "show": ["b3", "b4"]},
 ], {"b1": ("wf_pin", "pinned actions"), "b2": ("wf_version", "tag = version"), "b3": ("wf_test", "all tests"), "b4": ("wf_upload", "the artifact")}),
vs(SA, "What CI does in each environment", {"s1": "c_cideploy"}, [
  {"say": "Each deploy job runs one script, the same for every environment. Validate, plan, deploy; then run the job, wait for it, and check the result.", "show": ["s1", "b1", "b3"]},
  {"say": "And it keeps its own log in the environment's log volume, as an audit trail next to the cluster logs. This trap is the subject of the first real CI run, coming next.", "show": ["b2"]},
 ], {"b1": ("cd_steps", "validate · plan · deploy"), "b2": ("cd_trap", "keep the log"), "b3": ("cd_check", "check")}),
term(SA, "The first CI run: a red cross", "ci1", [
  {"say": "The first push of the workflow, as GitHub recorded it. Build: success, in about a minute. Deploy to dev: failure, after eleven minutes. QA was skipped, because dev failed.", "show": ["l1"]},
 ], label=GHLAB, width=124),
term(SA, "…for a deployment that worked", "ci_event0", [
  {"say": "But the deployment had worked: the job run succeeded, and every check passes on it. The cause was the log copying, at the very end. The folder didn't exist; the copy failed; and with set minus e, a failing command inside the exit trap becomes the script's exit code. Housekeeping turned a success into a failure.", "show": ["l1"]},
  {"say": "The fix: create the folder, and always exit with the deployment's own result. The lesson is general: anything that runs after the real work must never be able to change the verdict. A pipeline that cries wolf gets ignored."},
 ], label=EVLAB, width=124),
term(SA, "The fix, through dev and QA", "ci2", [
  {"say": "The fix, pushed: build, dev, then QA, all green. QA's run was its very first: the job created QA's tables, in the catalog OpenTofu had made an hour earlier.", "show": ["l1"]},
 ], label=GHLAB, width=124),
term(SA, "Dev's log, written by the CI run", "devlog", [
  {"say": "And the log the CI run kept in dev's volume. The deploy, as the non production identity; the run; and the seven deployment checks.", "show": ["l1"]},
 ], label=GHLAB, width=124),
vs(SA, "The deployment checks", {"s1": "c_validate"}, [
  {"say": "The checks themselves. Because the input is the course's fixed synthetic files, the right answer is known exactly. That's a smoke test for data pipelines: run on known input, compare with the known answer.", "show": ["s1", "b1"]},
  {"say": "Seven checks: the run succeeded; the job is tagged with the version we released, and runs that version's JAR; three days loaded; every row reconciled; seven hundred and forty two thousand, two hundred and ninety claims in silver; sixty eight thousand three hundred and seventy rows in gold. A unit test can't tell you a deployment is wired correctly. This can.", "show": ["b2"]},
 ], {"b1": ("vd_why", "known input → known answer"), "b2": ("vd_checks", "7 checks")}),
]
