from common import *

SD = "Test 10: deployment to production"

SCENES = [
{"type": "flow", "section": SD, "title": "The path to production", "grid": [5, 1], "box_w": 250, "box_h": 150,
 "nodes": [{"id": "p", "label": "push 2.0.1", "sub": "build + 64 tests", "pos": [0, 0], "color": "blue"},
           {"id": "d", "label": "dev", "sub": "deploy, run, 7 checks", "pos": [1, 0], "color": "green"},
           {"id": "q", "label": "QA", "sub": "deploy, run, 7 checks", "pos": [2, 0], "color": "green"},
           {"id": "r", "label": "release v2.0.1", "sub": "the learner, on GitHub", "pos": [3, 0], "color": "orange"},
           {"id": "x", "label": "prod", "sub": "approved; deploy, run, check", "pos": [4, 0], "color": "purple"}],
 "edges": [["p", "d", ""], ["d", "q", ""], ["q", "r", ""], ["r", "x", ""]],
 "steps": [
  {"say": "Test ten: a deployment to a separate environment. Two point zero point one had already gone through CI to dev and QA, with all seven checks in each, and QA had run nothing but deployment checks, as a release candidate should.", "show": ["p", "d", "q", "e1", "e2"]},
  {"say": "Production needs two things no program can give itself: a release, and a person's approval. The learner published the release v two point zero point one on GitHub, and approved the production deployment.", "show": ["r", "x", "e3", "e4"]},
 ]},
term(SD, "The release, through the gate", "ci3", [
  {"say": "The release's run, from GitHub's records. Build and test, then dev, QA and the pull request check skipped, because a tag deploys only to production. Then deploy prod: started when the learner approved, eleven minutes to deploy, run and check.", "show": ["l1"]},
 ], label=GHLAB, width=118),
term(SD, "Production's deployment log", "prodlog", [
  {"say": "And production's own log, kept in its log volume. The bundle created the two new jobs, the daily job and the reprocessing job, and updated the deployment check job. The run succeeded, and all seven checks passed on claims prod: version two point zero point one, its JAR, three days loaded, every row reconciled, and the known answers, seven hundred forty two thousand two hundred ninety claims and sixty eight thousand three hundred seventy gold rows.", "show": ["l1"]},
 ], label=RECLAB, width=124),
term(SD, "Every environment, one version", "versions", [
  {"say": "Today, every environment runs the same tested version: dev, QA and production, all two point zero point one, the same JAR file. Production's first daily run will be scheduled once its real feeds are agreed; the platform is ready for it.", "show": ["l1"]},
 ], width=110),
]
