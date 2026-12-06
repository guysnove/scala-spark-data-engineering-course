from common import *

SX = "Cost and operations"; SK = "Case study: Knight Capital, 2012"

SCENES = [
{"type": "table", "section": SX, "title": "What CI/CD costs here", "cols": ["Item", "Price", "This chapter"], "widths": [4.2, 4.0, 4.2],
 "rows": [["GitHub Actions minutes", "free for public repositories", "$0"],
          ["a deploy's job run (cluster)", "≈ 10 min × ($0.226 VM + $0.30/DBU)", "≈ $0.09 each, 9 runs ≈ $0.80"],
          ["cluster start-up", "billed; often most of a short run", "6–10 minutes per run"],
          ["OpenTofu state, logs", "storage", "cents"]],
 "steps": [
  {"say": "What it costs. GitHub's Actions minutes are free for public repositories, like the course's. Each deployment's job run is the real cost: about ten minutes of one node, around nine cents, and we ran nine of them, including rehearsals: about eighty cents. These are estimates from list prices; Chapter Twenty Nine reads the real bill.", "show": ["r1", "r2"]},
  {"say": "Notice that cluster start up was most of each run: six to ten minutes, against three or four of work. For a tiny smoke test, that's the main cost, and the main delay; Chapter Twenty Nine looks at how to cut it.", "show": ["r3", "r4"]},
 ]},
{"type": "statement", "section": SK, "title": "Case study: Knight Capital, 1 August 2012",
 "text": "A trading firm deployed new code to eight servers by hand. One was missed. In 45 minutes it sent over 4 million orders while trying to fill 212, and lost over $460 million.",
 "sub": "SEC order, 16 October 2013: Knight did not have adequate controls and procedures for code deployment and testing. A $12 million penalty. Knight settled without admitting or denying the findings.",
 "steps": [
  {"say": "A case study in deployment. On the first of August twenty twelve, Knight Capital, then a major US trading firm, began trading with new code that had been copied to its eight order routing servers by hand, over several days. One server was missed. On that server, a flag reused by the new code woke up old code that should have been dead for years.", "show": ["s"]},
  {"say": "In the first forty five minutes of trading, its router sent more than four million orders into the market, while trying to fill just two hundred and twelve customer orders. Knight lost more than four hundred and sixty million dollars. The S E C found that Knight lacked adequate controls and procedures for code deployment and testing, and Knight paid a twelve million dollar penalty, without admitting or denying the findings.", "show": ["sub"]},
 ]},
{"type": "table", "section": SK, "title": "What the SEC found missing, and what our pipeline does", "cols": ["Missing at Knight (per the SEC order)", "In our pipeline"], "widths": [6.0, 6.4],
 "rows": [["a second technician to review each deployment", "a required reviewer approves every production deployment"],
          ["controls for orderly deployment of new code", "one script deploys every environment the same way; no hand copying"],
          ["retesting dead code left on servers", "the bundle replaces the whole job; no leftovers on a cluster"],
          ["controls to halt aberrant behaviour", "deployment checks against a known answer; a failure stops promotion"]],
 "steps": [
  {"say": "The S E C listed what was missing. No second technician reviewed the deployment. No controls ensured new code was deployed in an orderly way. Old code left on servers wasn't retested. And nothing halted the system when it behaved abnormally.", "show": ["r1", "r2", "r3", "r4"]},
  {"say": "Our pipeline is tiny by comparison, but look at the second column: a reviewer approves every production deployment; one script deploys every environment the same way, so nobody copies files by hand; every deploy replaces the whole job definition; and checks against a known answer stop a bad version before it moves on. Automation doesn't remove judgment. It removes the steps where a tired person can forget one server out of eight."},
 ]},
]
