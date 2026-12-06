from common import *

SS = "SLOs and checks"

SCENES = [
{"type": "table", "section": SS, "title": "SLI, SLO, SLA", "cols": ["", "What it is", "Our example"], "widths": [1.6, 5.0, 5.8],
 "rows": [["SLI", "an indicator: something you measure", "% of rows quarantined on a day"],
          ["SLO", "an objective: the target for that measure", "at most 2% (warning), 5% (critical)"],
          ["SLA", "an agreement: a promise with consequences", "e.g. 'claims loaded by 7:00, or credits' (none here)"],
          ["error budget", "how much failure the SLO allows", "99% of days on time = about 3 late days a year"]],
 "steps": [
  {"say": "Three terms you'll hear in every operations team. An S L I, a service level indicator, is something you measure: here, the percentage of a day's rows that were quarantined.", "show": ["r1"]},
  {"say": "An S L O, an objective, is the target for that measure: at most two percent, and above five percent something is seriously wrong. An S L A is an agreement with a customer, with consequences when it's missed, such as service credits. We don't have one in this course.", "show": ["r2", "r3"]},
  {"say": "And the error budget: no target is a hundred percent. Ninety nine percent of days on time allows about three late days a year. When the budget runs out, a team stops shipping features and fixes reliability. When there's budget left, it can take more risk.", "show": ["r4"]},
 ]},
vs(SS, "SLOs as code", {"s1": "c_slo"}, [
  {"say": "Our objectives, written as a Scala case class. Each field is one promise, with a comment that says why it has that value. Normally about one percent of rows break a rule, so two percent is worth a look, and five percent means something upstream changed.", "show": ["s1", "b1"]},
  {"say": "Volume within thirty percent of the recent median, the mean amount within twenty five percent, and a run no slower than one and a half times the recent median, and never over fifteen minutes. Because it's code, a change to an objective is reviewed, versioned and tested, like any other change.", "show": []},
 ], {"b1": ("sl_slo", "seven promises, with reasons")}),
vs(SS, "The checks: pure functions", {"s1": "c_checks"}, [
  {"say": "The checks are plain functions: measurements in, a result out. No Spark, no cluster. The quarantine rate: below the warning level it's OK; above it, it's a warning, or critical beyond five percent.", "show": ["s1", "b1"]},
  {"say": "And the drift checks, for volume and the mean amount, compare today with the median of earlier days. Always earlier days only: a day must never be part of its own baseline, or a bad day would partly excuse itself. With no history yet, there's nothing to compare, so the check passes and says so.", "show": ["b2"]},
 ], {"b1": ("ck_q", "OK, WARNING, CRITICAL"), "b2": ("ck_drift", "today vs earlier days")}),
term(SS, "Testing the checks", "obs_tests", [
  {"say": "Because they're pure functions, they're easy to test. Each test is one sentence about the platform's behaviour. A normal day passes. A missing day fails freshness. Amounts sent in cents: the job would be green, but the mean amount check is not. That test was written before the incident you're about to see.", "show": ["l1"]},
  {"say": "And the listener is tested too, on a local Spark session: every stage gets the right step's name, and a performance budget catches an extra shuffle. We'll come back to that one."},
 ], label=LOCLAB, width=124),
term(SS, "All of it, on every change", "tests", [
  {"say": "The full suite: fifty four tests, including the governance policy from Chapter Twenty Seven and the observability code from this chapter. CI runs all of them on every change.", "show": ["l1"]},
 ], label=LOCLAB, width=118),
]
