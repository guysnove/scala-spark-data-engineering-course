from common import *

SG = "Git, versions and releases"

SCENES = [
{"type": "cards", "section": SG, "title": "A Git workflow for a data platform", "cols": 2,
 "cards": [{"head": "Short-lived branches", "body": "Work on a branch, open a pull request; CI builds and tests it before anyone reviews.", "color": "blue"},
           {"head": "main is always releasable", "body": "Merging deploys to dev and QA automatically, so main is always tested in both.", "color": "green"},
           {"head": "Versions: MAJOR.MINOR.PATCH", "body": "1.2.0 → 1.2.1 for a fix, 1.3.0 for a feature, 2.0.0 when something breaks for users.", "color": "orange"},
           {"head": "Releases are tags", "body": "v1.2.0 marks one exact commit. Production only ever runs a tagged commit.", "color": "purple"}],
 "steps": [
  {"say": "The Git workflow. Work happens on short lived branches. A pull request runs the build and every test before a reviewer even looks: reviewers spend their time on the design, not on whether it compiles.", "show": ["c1"]},
  {"say": "Merging to main deploys to dev and QA automatically, so main is always something tested twice. This style is often called trunk based development.", "show": ["c2"]},
  {"say": "Versions follow semantic versioning: major, minor, patch. A fix bumps the patch; a new feature the minor; a breaking change the major. And a release is a Git tag, v one point two point zero, that marks one exact commit. Production only ever runs a tagged commit, so you always know precisely what's running.", "show": ["c3", "c4"]},
 ]},
term(SG, "Our history", "git_log", [
  {"say": "Our history for this chapter's code. The workflow, its first fix, the tag v one point two point zero on the released commit, then one point three point zero, and a revert back to one point two point zero. We'll see why each one happened. And the tags on GitHub: just one release so far.", "show": ["l1"]},
 ], label=LOCLAB.replace("sbt · Spark 4.1.0 (local) · Scala 2.13.16 · Java 21", "git"), width=110),
]
