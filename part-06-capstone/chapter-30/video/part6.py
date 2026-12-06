from common import *

SF = "Tests 3, 6, 7: duplicates, failures, retries"

SCENES = [
term(SF, "Test 3: the same file, sent twice", "dup", [
  {"say": "Test three: a duplicate. The clearinghouse re sent the sixth of November's file, under a new name, with the same bytes. We ran the day again. The file log tells the story: the original file, loaded again, because the same name is a re run; and the re sent copy, marked duplicate, zero rows, with the reason: same bytes as the original, already loaded.", "show": ["l1"]},
  {"say": "And silver is unchanged, to the cent: nine hundred ninety one thousand six hundred twenty four claims, the same total amount. A duplicate file is harmless twice over: the fingerprint catches it, and even without that, the loads are idempotent."},
 ], label=SCNLAB, width=124),
term(SF, "Test 6: a file cut off in transfer", "runC", [
  {"say": "Test six, planned this time: a failed job. Day seven's file arrived cut off half way through the transfer. Validation read it to the end, hit the end of the compressed stream too early, and rejected it: unexpected end of Z lib input stream. Nothing reached bronze. The ingest task failed the run, on purpose, and the monitor reported freshness critical.", "show": ["l1"]},
 ], label=SCNLAB, width=124),
{"type": "cards", "section": SF, "title": "Retry, or repair?", "cols": 2,
 "cards": [{"head": "Automatic retry", "body": "The same task again, after an interval. For blips: a busy cloud, a waking database.", "color": "blue"},
           {"head": "Repair", "body": "Re-run only the failed tasks of a run, after a person fixed the cause. Pass the job parameters.", "color": "green"}],
 "steps": [
  {"say": "Test seven: a retry. There are two kinds. An automatic retry runs the same task again after an interval: right for blips, like the quota, or a database waking from pause; our enrollment task has one for exactly that reason.", "show": ["c1"]},
  {"say": "A repair re runs only the failed tasks of a run, after someone fixed the cause. Here, the cause is upstream: the clearinghouse must re send the file. No automatic retry would help.", "show": ["c2"]},
 ]},
term(SF, "Test 7: the file re-sent, the run repaired", "runC2", [
  {"say": "The clearinghouse re sent the complete file. Meanwhile, the enrollment system had moved two percent of members to another plan. So the repair re ran enrollment and ingest, and every task after them, with the day passed explicitly. Every task succeeded: the same run, now green, with its whole history visible.", "show": ["l1"]},
 ], label=SCNLAB, width=150),
term(SF, "Day 7, verified", "day7", [
  {"say": "Verified. The file log holds both decisions for the same file name: rejected, with the reason, then loaded, three hundred thousand rows. And all seven monitor checks for day seven are OK, including silver against the file.", "show": ["l1"]},
 ], label=SCNLAB, width=124),
term(SF, "Plan history, after the change", "scd2", [
  {"say": "And the plan history. Three hundred ninety nine rows closed, one per member who changed plan; twenty thousand current rows. Member M zero zero zero three two: Medicaid until the sixth of November, Medicare Advantage from the seventh.", "show": ["l1"]},
 ], label=SCNLAB, width=124),
term(SF, "Each claim, priced by the right plan", "pit", [
  {"say": "So in gold, a claim of this member's from early November counts under Medicaid, and one from the eighth would count under Medicare Advantage. August's totals include our late arrival. Every claim has a plan: there's no row for claims without one.", "show": ["l1"]},
 ], label=SCNLAB, width=110),
]
