from common import *

SV = "Release, approval and rollback"

SCENES = [
vs(SV, "Production: only for a tag, only after approval", {"s1": "c_wf_prod"}, [
  {"say": "The production job. It runs only for a version tag, or a deliberate manual run. And it uses GitHub's prod environment, which holds the production secret and requires a reviewer: the run stops and waits until a person approves.", "show": ["s1", "b1", "b2"]},
  {"say": "Then the same script, for prod. Nothing about production is special code: it's the same steps, gated.", "show": ["b3"]},
 ], {"b1": ("wf_prod_if", "tags only"), "b2": ("wf_prod_env", "approval + prod secret"), "b3": ("wf_run", "same steps")}),
term(SV, "The first release: rejected by the gate", "ev_reject", [
  {"say": "The first release, v one point two point zero, published on GitHub by the learner. The build passed; the production job was rejected in one second: tag v one point two point zero is not allowed to deploy to prod. The environment's rule, v star, had been added as a branch rule, the dialog's default, instead of a tag rule.", "show": ["l1"]},
  {"say": "Annoying, and exactly right: the gate refused something it hadn't been told to allow. Fixed in the settings, the job re ran, waited for approval, the learner approved, and eleven minutes later production was deployed."},
 ], label=EVLAB, width=124),
term(SV, "Production's log", "prodlog", [
  {"say": "Production's deployment log: deployed by the production identity into its own folder; the job created; the run; and all seven checks passed on claims prod.", "show": ["l1"]},
 ], label=GHLAB, width=124),
term(SV, "The production run, as recorded", "prodrun", [
  {"say": "The run itself, as the Jobs A P I recorded it: six minutes for the cluster to start, then about three and a half minutes for the probe and three days of claims.", "show": ["l1"]},
 ], label=RECLAB, width=110),
term(SV, "The deployment checks, run again today", "check_prod", [
  {"say": "And the production checks, run again today against that run: still all green. A deployment check is just as useful the day after: it tells you whether production is still what you released.", "show": ["l1"]},
 ], width=124),
{"type": "cards", "section": SV, "title": "Rolling back", "cols": 3,
 "cards": [{"head": "Revert, and let CI redeploy", "body": "Revert in Git; CI rebuilds and redeploys the old version.", "color": "blue"},
           {"head": "Redeploy a release", "body": "Run the workflow from the previous tag, for one environment.", "color": "green"},
           {"head": "Data needs its own plan", "body": "Code rolls back; data doesn't. Delta time travel, re-runs.", "color": "orange"}],
 "steps": [
  {"say": "Rolling back. Two ways for code. Revert the change in Git, and let CI rebuild the old version and deploy it through every check. Or run the workflow manually from the previous release's tag, for one environment.", "show": ["c1", "c2"]},
  {"say": "And data needs its own plan: rolling back code doesn't un write what a bad run wrote. That's what Delta's time travel and our idempotent, re runnable loads are for.", "show": ["c3"]},
 ]},
term(SV, "A real rollback", "rollback", [
  {"say": "We did one, for real. Version one point three point zero rewrote the operations helpers, passed dev and QA, and was never released. The learner decided to keep one point two point zero everywhere. So the change was reverted in Git, leaving the code identical to the v one point two point zero tag, and pushed.", "show": ["l1"]},
 ], label=EVLAB, width=124),
term(SV, "The rollback, through CI", "ci5", [
  {"say": "CI did the rest: built one point two point zero, deployed it to dev, then QA, with every check. All three environments now run the same released version. A rollback that's just another deployment is a rollback you can trust at three in the morning.", "show": ["l1"]},
 ], label=GHLAB, width=124),
term(SV, "Every deployment, kept", "deploylogs", [
  {"say": "And every deployment's log, in each environment's volume: version, GitHub run number, and exit code in the file name. Dev and QA show one point two, one point three, and one point two again; production, its one release.", "show": ["l1"]},
 ], width=124),
]
