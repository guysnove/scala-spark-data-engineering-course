from common import *

SR = "Retention and data quality"

SCENES = [
{"type": "table", "section": SR, "title": "A retention schedule", "cols": ["Data", "Keep", "Why", "How it's enforced"], "widths": [3.0, 2.2, 3.6, 4.2],
 "rows": [["claims, members (silver, bronze)", "7 years", "company policy for claim records", "tag; a scheduled delete job"],
          ["raw landing files", "7 years, Cool after 30 days", "same records, rarely read", "storage lifecycle rule"],
          ["quarantined rows", "90 days", "only for fixing feeds", "scheduled DELETE (dry run shown)"],
          ["shares, run logs", "3 and 2 years", "reporting, operations", "tag; scheduled delete"],
          ["audit logs", "365 days", "security review", "lifecycle rule on the audit account"],
          ["Delta history", "30 days (files 7)", "time travel, recovery", "table properties + VACUUM"]],
 "steps": [
  {"say": "Retention: keep data as long as you need it, and no longer. Data you've deleted can't leak. A retention schedule says, for each kind of data, how long and why. The periods here are our company's policy; real ones come from law, contracts and the business.", "show": ["r1", "r2", "r3"]},
  {"say": "Each row also says how it's enforced. Storage lifecycle rules for files, scheduled deletes for tables, tags so the schedule is visible in the catalog, and Delta properties for how long old versions are kept for time travel.", "show": ["r4", "r5", "r6"]},
 ]},
term(SR, "Retention, enforced", "retention", [
  {"say": "The retention script. A lifecycle rule on the landing files: to the cheaper Cool tier after thirty days, deleted after two thousand five hundred and fifty five days, which is seven years. The quarantine dry run: zero rows are older than ninety days, because all our data is from November. The schedule is in place for when they are.", "show": ["l1"]},
  {"say": "And Delta: old table versions are kept thirty days, removed files seven, and a VACUUM dry run shows no files to delete yet. Note the honest limit of time travel: it's for recovering from mistakes, not a retention policy. After VACUUM, old versions are gone."},
 ], width=110),
term(SR, "Quality rules the table enforces", "constraints", [
  {"say": "Data quality governance: quality rules with owners, enforced where the data lives. Silver claims now carries two CHECK constraints from the policy: amounts are never negative, and the status is one of four values.", "show": ["l1"]},
 ], label=SQLLAB, width=124),
term(SR, "…whoever writes, and however", "eng_write_dev", [
  {"say": "The engineer, in dev, where it's allowed to write, tries to insert a claim with a negative amount. Refused, by the table itself, naming the rule and the value. Not by the pipeline's validation, which this insert bypassed, but by Delta. A rule in the table can't be skipped by a tool that forgot to check.", "show": ["l1"]},
 ], label=SQLLAB, width=124),
{"type": "cards", "section": SR, "title": "Data quality governance: the whole picture", "cols": 2,
 "cards": [{"head": "Rules with owners", "body": "Each rule has a steward who decides it and answers for it: claims operations owns the amount and status rules.", "color": "blue"},
           {"head": "Enforced in layers", "body": "Pipeline validation and quarantine (Ch. 25), table constraints (here), the quality gate (Ch. 26 exercise).", "color": "green"},
           {"head": "Measured", "body": "Quarantine counts in the run log; scan results in ops. Trends tell you a feed is getting worse.", "color": "orange"},
           {"head": "Visible", "body": "Auditors read run logs and scan results; nobody needs access to claims to see quality.", "color": "purple"}],
 "steps": [
  {"say": "Data quality governance, as a whole. Rules have owners: a steward who decides each rule and answers for it. Rules are enforced in layers: validation and quarantine in the pipeline, constraints in the tables, and a quality gate that stops a bad run.", "show": ["c1", "c2"]},
  {"say": "Quality is measured, in the run log and the scan results, so a slowly worsening feed shows up as a trend. And it's visible: our auditor role reads those logs without ever touching a claim.", "show": ["c3", "c4"]},
 ]},
term(SR, "The auditor reads the scan results", "au_scan", [
  {"say": "As the auditor: the scan results, per run. The first run, eleven untagged; the repaired run, eleven tagged. Oversight of quality and classification, from the ops schema alone.", "show": ["l1"]},
 ], label=SQLLAB, width=110),
]
