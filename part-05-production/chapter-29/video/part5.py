from common import *

SI = "Incident 1: detect and diagnose"

SCENES = [
{"type": "statement", "section": SI, "title": "Incident 1: the plan",
 "text": "Upstream sends day 4 with every amount in cents, and no decimal point: 143830 for $1,438.30.",
 "sub": "Made on purpose (MakeData --cents=2026-11-04), loaded for real into claims_dev. Every value still parses, so no rule rejects it.",
 "steps": [
  {"say": "The first incident. A realistic one: the system that sends us claims changes its format overnight. Day four arrives with every amount in cents, with no decimal point. One four three eight three zero, meaning fourteen hundred and thirty eight dollars and thirty cents.", "show": ["s"]},
  {"say": "We made that file on purpose, with the data generator, and loaded it for real into the dev catalog. Here's what makes it dangerous: every value is still a perfectly readable, non negative number. None of our business rules rejects it. The job will be green.", "show": ["sub"]},
 ]},
term(SI, "The run: load green, monitor red", "i1_run", [
  {"say": "The daily run for day four, from the Jobs API. The load: a hundred and eleven seconds to start the cluster, eighty nine to run, and success. Three hundred thousand rows read, one percent quarantined, merged into silver. Without a monitor, that's the end of the story, and nobody knows.", "show": ["l1"]},
  {"say": "But the monitor ran next, and failed the run, twenty one seconds later."},
 ], label=INCLAB, width=110),
term(SI, "Why it failed", "i1_error", [
  {"say": "Why? The task's error says it in one line: one critical check failed for day four. The mean amount: a hundred and twenty four thousand, eight hundred and seventy one dollars, where twelve hundred and fifty was expected, give or take twenty five percent.", "show": ["l1"]},
 ], label=INCLAB, width=124),
term(SI, "Every check, from the health table", "i1_health", [
  {"say": "The health table has the whole picture. Freshness OK, reconciliation OK, quarantine rate a normal one percent, volume normal. Only the distribution is wrong: plus nine thousand eight hundred and eighty nine percent against the three earlier days. This is why you check distributions, not just counts.", "show": ["l1"]},
  {"say": "And a duration warning, which we'll come back to in the performance section. It's not what it seems."},
 ], label=INCLAB, width=150),
{"type": "bullets", "section": SI, "title": "Diagnosis: from symptom to cause", "numbered": True,
 "items": ["Contain: tell the data's users the day's numbers are wrong", "Compare the day with earlier days: what exactly is different?",
           "Look at the raw input: what did we actually receive?", "Measure the impact: which tables, how many rows?", "Ask 'why?' until you reach something you can fix"],
 "steps": [
  {"say": "Now, diagnosis. The runbook for a data quality alert starts with containment: tell the people who use the data that today's numbers are wrong, before they make decisions with them.", "show": ["i1"]},
  {"say": "Then compare the bad day with good days, look at what we actually received, measure the impact, and keep asking why until you reach something you can fix. Every step is a query, because everything we need is in tables.", "show": ["i2", "i3", "i4", "i5"]},
 ]},
term(SI, "Compare the days", "i1_diag1", [
  {"say": "Compare the days, in the raw bronze table. Same row count every day. But day four's mean raw amount is a hundred times larger. And the count of amounts with a decimal point: about two hundred ninety nine thousand five hundred on normal days; on day four, eleven hundred and thirty nine. Those few are the quoted amounts with a thousands separator, a format the sender didn't change.", "show": ["l1"]},
 ], label=INCLAB, width=124),
term(SI, "Look at what we received", "i1_diag2", [
  {"say": "And the raw text itself: on day three, amounts like two thousand one hundred and two dollars seventy eight. On day four, one four three eight three zero. Bronze keeps the input exactly as received, and that's what makes this diagnosis possible.", "show": ["l1"]},
 ], label=INCLAB, width=110),
term(SI, "The impact on silver", "i1_history", [
  {"say": "The impact. Silver's Delta history shows every change, who made it and when. Version fifty six is the bad load, by the pipeline's identity. Its metrics: two hundred and twenty two thousand claims inserted with cents. And worse, fifty nine thousand existing claims updated: their newer versions overwrote good amounts with bad ones. So the damage reaches back into older months.", "show": ["l1"]},
 ], label=INCLAB, width=110),
term(SI, "The impact on gold", "i1_impact", [
  {"say": "And gold, the numbers people report. Paid claims for November: seven hundred and seventeen million dollars. For October, seven and a half billion. We'll see the real values after recovery. If this had been production, these numbers would have been in front of finance the next morning.", "show": ["l1"]},
 ], label=INCLAB, width=110),
]
