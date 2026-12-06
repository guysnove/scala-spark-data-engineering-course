from common import *

SX = "Exercises"

SCENES = [
{"type": "cards", "section": SX, "title": "Guided exercises", "cols": 2,
 "cards": [{"head": "Guided 1 · Sources and ingestion (done together)", "body": "Configure sources; fingerprint, validate, decide; bronze with lineage.", "color": "blue"},
           {"head": "Guided 2 · History and gold (done together)", "body": "Claim history, plan history (SCD2), the point-in-time join.", "color": "green"},
           {"head": "Guided 3 · The ten tests (done together)", "body": "Run the scenarios; verify each one with a query, not a green run.", "color": "orange"},
           {"head": "Guided 4 · Measure, then release (done together)", "body": "Performance experiments; release a version to production.", "color": "purple"}],
 "steps": [
  {"say": "Time to practise. Four guided exercises, done together in this chapter: sources and ingestion; history and gold; the ten tests, each verified with a query; and measuring, then releasing to production. The exercises file lists every command and the results we got.", "show": ["c1", "c2", "c3", "c4"]},
 ]},
{"type": "cards", "section": SX, "title": "Independent exercises", "cols": 3,
 "cards": [{"head": "A · A third sender", "body": "Add a TPA sending pipe-delimited files. Configuration plus a test.", "color": "blue"},
           {"head": "B · A late-arrival alert", "body": "Warn when more than 30% of a day's claims had care over 60 days earlier.", "color": "green"},
           {"head": "C · Which plan, on which day?", "body": "A point-in-time lookup for one member, from the SCD2 table.", "color": "orange"}],
 "steps": [
  {"say": "Three independent exercises. A: a third sender, a third party administrator sending pipe delimited files; it should take configuration and a test, no new reader. B: a late arrival alert, a warning when more than thirty percent of a day's claims had care over sixty days earlier.", "show": ["c1", "c2"]},
  {"say": "And C: which plan was a member on, on a given day? A point in time lookup, from the plan history. Pause here and try them. The solutions follow.", "show": ["c3"]},
 ]},
term(SX, "Solutions", "solutions", [
  {"say": "The solutions, run as tests against a copy of the project. A: a pipe delimited file is recognised by its name, its header validated with its own delimiter, and read into the same bronze shape, labelled with its source: one configuration entry. B: day six's real numbers, nineteen point eight percent late, pass; a held back batch would warn.", "show": ["l1"]},
  {"say": "C: on the real plan history, member M zero zero zero three two was on Medicaid on the first of November and on Medicare Advantage on the eighth, and an unknown member has no plan. Three tests, all passing."},
 ], label=LOCLAB, width=124),
]
