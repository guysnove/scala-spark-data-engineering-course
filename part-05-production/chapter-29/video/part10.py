from common import *

SE = "Reliability engineering"

SCENES = [
{"type": "cards", "section": SE, "title": "Reliability engineering, in six habits", "cols": 3,
 "cards": [{"head": "Expect failure", "body": "Files arrive late, formats change, clusters don't start. Design for it.", "color": "blue"},
           {"head": "Make re-runs safe", "body": "Idempotent writes turn mistakes into non-events.", "color": "green"},
           {"head": "Measure what users need", "body": "SLOs on the data, not just the job.", "color": "orange"},
           {"head": "Small blast radius", "body": "Try changes in dev first; restore needs the owner.", "color": "purple"},
           {"head": "Write it down", "body": "Runbooks before the incident; reports after it.", "color": "gray"},
           {"head": "Learn without blame", "body": "Ask what let the error through, not who made it.", "color": "blue"}],
 "steps": [
  {"say": "Reliability engineering is less about clever technology than about habits. Expect failure: files arrive late, formats change, clusters fail to start. All three happened today. And make re-runs safe: idempotency saved us twice.", "show": ["c1", "c2"]},
  {"say": "Measure what users need, which is correct data, not just finished jobs. Keep the blast radius small: changes go to dev first, and a dangerous step like restoring a table needs a different, more privileged identity.", "show": ["c3", "c4"]},
  {"say": "Write it down: runbooks before the incident, reports after it. And learn without blame: ask what let the error through, because the next person will make a different mistake, and the system should catch that one too.", "show": ["c5", "c6"]},
 ]},
vs(SE, "A runbook", {"s1": "c_runbook"}, [
  {"say": "A runbook is what the person on call follows at three in the morning, half awake. This one is for a data quality alert. It starts with containment: tell people the numbers are suspect.", "show": ["s1", "b1"]},
  {"say": "And the recovery steps are the ones we learned the hard way today: find the version before the bad load in the table's history, restore it as the owner, then reload the day from the corrected file. Written while it's fresh, it saves the next person the twenty four minutes it took us.", "show": ["b2"]},
 ], {"b1": ("rb_contain", "first: contain"), "b2": ("rb_recover", "restore, then reload")}),
{"type": "table", "section": SE, "title": "The runbooks", "cols": ["You see", "Runbook", "First step"], "widths": [4.6, 3.6, 4.2],
 "rows": [["the load task failed", "pipeline-failed.md", "read the error; was it retried?"],
          ["freshness CRITICAL", "stale-data.md", "is the file in landing?"],
          ["mean_amount, quarantine, silver_vs_bronze", "data-quality-alert.md", "contain: warn the data's users"],
          ["duration WARNING", "slow-run.md", "which step? compare stage metrics"],
          ["a higher bill than expected", "cost-spike.md", "is anything still running?"]],
 "steps": [
  {"say": "Five runbooks, one per kind of alert, all in the repository next to the code they describe, and reviewed like code. Each starts from what the on call person sees, and ends with the data verified, not just the job green.", "show": ["r1", "r2", "r3", "r4", "r5"]},
 ]},
{"type": "table", "section": SE, "title": "Production readiness review: 1.4.1", "cols": ["Question", "Answer"], "widths": [8.4, 4.0],
 "rows": [["tested, versioned, deployed the same way every time?", "yes (Chapter 28)"],
          ["SLOs written down and measured?", "yes: 7 checks"],
          ["a green run with wrong data detected?", "yes, since 1.4.1"],
          ["can we recover data from a bad load? tested?", "yes: restore + reload"],
          ["will a failure reach a person without anyone looking?", "no: no notification set up"],
          ["is the performance baseline fair?", "no: cold vs warm"],
          ["is the input checked against an agreed contract?", "no: header only"]],
 "steps": [
  {"say": "Before a system is trusted with real work, a production readiness review asks: when it breaks, will we know, and can we fix it? Each answer needs evidence. Ours: the deployment process, the SLOs, detection of wrong data, and a tested recovery: yes.", "show": ["r1", "r2", "r3", "r4"]},
  {"say": "And three honest noes. Nobody is notified without looking. The performance baseline isn't fair. And the input format isn't agreed with the sender. So the decision, written in the review: ready for dev and QA; not for production until those three are closed. A review that can say no is the only kind worth doing.", "show": ["r5", "r6", "r7"]},
 ]},
]
