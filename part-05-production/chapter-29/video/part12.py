from common import *

SX = "Exercises"

SCENES = [
{"type": "cards", "section": SX, "title": "Guided exercises", "cols": 2,
 "cards": [{"head": "Guided 1 · Instrument the pipeline (done together)", "body": "Structured logs, a Spark listener, stage metrics as a table.", "color": "blue"},
           {"head": "Guided 2 · SLOs as code (done together)", "body": "Write the checks as pure functions; test each one.", "color": "green"},
           {"head": "Guided 3 · An incident (done together)", "body": "Bad file in; detect, diagnose, restore, reload, verify, report.", "color": "orange"},
           {"head": "Guided 4 · A late file (done together)", "body": "Fail, retry, alert; repair the run, with the right day.", "color": "purple"}],
 "steps": [
  {"say": "Time to practise. Four guided exercises, done together in this chapter: instrumenting the pipeline; objectives as code, with tests; a full incident, from the bad file to the report; and a late file, with retries and a repair. The exercises file lists every step, with the results we got.", "show": ["c1", "c2", "c3", "c4"]},
 ]},
{"type": "cards", "section": SX, "title": "Independent exercises", "cols": 3,
 "cards": [{"head": "A · A plausibility rule", "body": "Quarantine amounts above $100,000. Test it on the incident file.", "color": "blue"},
           {"head": "B · A fair baseline", "body": "Judge a run's duration only against runs of the same kind.", "color": "green"},
           {"head": "C · No default day", "body": "A run without a valid day must fail before Spark starts.", "color": "orange"}],
 "steps": [
  {"say": "Three independent exercises, each an open action from today's incidents. A: a plausibility rule: quarantine any claim line above a hundred thousand dollars, and test it on the real incident file. B: a fair baseline: judge a run's duration only against earlier runs of the same kind.", "show": ["c1", "c2"]},
  {"say": "And C: no default day: a run without a valid day must fail immediately, before Spark even starts. Pause here and try them. The solutions follow.", "show": ["c3"]},
 ]},
term(SX, "Solutions: run against a copy of the project", "solutions", [
  {"say": "The solutions, run as tests against a copy of the project. A: an amount in cents gets a new issue, amount above maximum; a normal amount doesn't. And on the real incident file, three hundred thousand rows: sixty point four percent quarantined. The quarantine rate check would have been critical, and the run would have failed before silver changed at all. A rule like this turns a silent incident into a loud one.", "show": ["l1"]},
  {"say": "B: today's real day five run, fifty five seconds, judged against the one earlier daily run: OK. Against the warm runs, it was a false warning. C: a missing day, an empty one, and the thirteenth month all fail before Spark starts. Four tests, all passing."},
 ], label=LOCLAB, width=124),
]
