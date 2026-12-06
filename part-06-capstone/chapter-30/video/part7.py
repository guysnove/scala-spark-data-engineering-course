from common import *

SR = "Test 8: full reprocessing"

SCENES = [
vs(SR, "Rebuild everything, and prove it", {"s1": "c_reprocess"}, [
  {"say": "Test eight: a full reprocessing request. Perhaps a business rule changed, or a bug corrupted silver. The reprocessing job empties silver and its history and quarantine, then replays every day in bronze, in order, through the same code the daily job uses.", "show": ["s1", "b1", "b2"]},
  {"say": "And it doesn't just finish. It measures the totals before and after, and fails unless they're identical. A rebuild you can't verify is a rebuild you can't trust.", "show": ["b3"]},
 ], {"b1": ("rp_delete", "empty silver"), "b2": ("rp_replay", "replay every day"), "b3": ("rp_check", "prove: before = after")}),
term(SR, "Run D", "runD", [
  {"say": "Run D: about two minutes to start the cluster, three and a half minutes of work, success.", "show": ["l1"]},
 ], label=SCNLAB, width=110),
term(SR, "Before and after, to the cent", "reprocess", [
  {"say": "And its own record. Five days replayed. Silver: one million two hundred thirty four thousand four hundred ten claims, and the total amount, identical to the cent. The history: one million four hundred eighty four thousand versions, identical. Quarantine, identical. Both gold tables, identical.", "show": ["l1"]},
  {"say": "And notice the two gold totals: paid by member and paid by plan are the same seven hundred seventy one million dollars. The point in time join lost no claim and counted none twice. That's a reconciliation you get for free when two reports are built independently from the same data."},
 ], label=SCNLAB, width=124),
]
