from common import *

SR = "Incident 1: recover"

SCENES = [
term(SR, "The obvious fix: re-run with a corrected file", "i1_rerun", [
  {"say": "The sender fixes the file, and we do the obvious thing: run day four again. The loads are idempotent, so that's safe. And the monitor says: every check OK. Incident closed?", "show": ["l1"]},
  {"say": "No. Look at silver: two hundred and eighty one thousand claims whose latest version came from day four's file still have a mean of a hundred and twenty four thousand dollars. The re-run fixed bronze, and silver kept the bad rows."},
 ], label=INCLAB, width=150),
{"type": "compare", "section": SR, "title": "Why the re-run didn't fix silver",
 "left": {"head": "The merge rule (Chapter 25)", "color": "blue", "items": ["update a claim only if the new row has a higher version", "…or the same version and a later update time", "right for normal re-sends: they change nothing"]},
 "right": {"head": "A correction", "color": "orange", "items": ["same claims, same versions, same update times", "so the merge keeps the bad rows", "and the monitor only checked the file: a blind spot"]},
 "steps": [
  {"say": "Why? The merge into silver updates a claim only when the incoming row has a higher version, or the same version and a later update time. That's right for normal traffic: a re-sent file changes nothing, exactly as we wanted in Chapter Twenty Five.", "show": ["L"]},
  {"say": "But a correction has the same claims, the same versions and the same times as the bad rows. So the merge kept the bad ones. And our monitor computed the mean from the file, which was now correct. Nothing compared silver with the file. A blind spot, found by a real recovery attempt.", "show": ["R"]},
 ]},
vs(SR, "1.4.1: does silver agree with the file?", {"s1": "c_silver"}, [
  {"say": "So the first fix is to the monitor. Version one point four point one adds a check: for each day, the mean amount of the silver claims whose latest version came from that day's file must be within five percent of the file's own mean. Lineage makes it possible: silver knows each claim's file.", "show": ["s1", "b1", "b2"]},
 ], {"b1": ("ck_silver_why", "why: the blind spot"), "b2": ("ck_silver", "silver vs the file")}),
term(SR, "The new check, on the real broken state", "i1_health141", [
  {"say": "Deployed to dev, and run on the data exactly as it was. Every old check: OK. The new one: critical. A hundred and twenty four thousand dollars in silver, against twelve hundred and fifty one in the file. Now the monitor sees what we saw.", "show": ["l1"]},
 ], label=INCLAB, width=150),
term(SR, "Recover: restore silver, then reload", "i1_restore", [
  {"say": "Now the data. Silver's history says version fifty five is the last version before the bad load. Delta can restore a table to any version it still keeps. This needs the table's owner, the platform's identity, not the pipeline's: a deliberate, reviewed step. Seven hundred and forty two thousand claims, a mean of twelve hundred and fifty dollars, exactly as before day four.", "show": ["l1"]},
  {"say": "Then day four is loaded again from the corrected file. Bronze, quarantine and gold are rebuilt by the run itself."},
 ], label=INCLAB, width=150),
term(SR, "Verified", "i1_recovered", [
  {"say": "And verified, by every check, including the new one: silver's day four claims average twelve hundred and fifty one dollars thirty three, against the file's twelve fifty one sixteen. Every day's file now looks the same in silver.", "show": ["l1"]},
  {"say": "And gold is back to sensible numbers: thirteen point four million dollars paid for November, two hundred and forty nine million for October. The incident took twenty four minutes from the alert to verified data."},
 ], label=INCLAB, width=124),
term(SR, "The timeline, as kept", "i1_timeline", [
  {"say": "During an incident, keep a timeline as you go, with exact times. It's the backbone of the report you write afterwards, and it's very hard to rebuild from memory. Ours, from landing the bad file to closing the incident.", "show": ["l1"]},
 ], label=INCLAB, width=124),
{"type": "bullets", "section": SR, "title": "Root cause: five whys", "numbered": True,
 "items": ["Why were amounts wrong? The file's amounts were in cents.", "Why were they accepted? The only rules: readable, and not negative.",
           "Why didn't the re-run fix silver? The merge keeps rows with the same version.", "Why did the monitor say OK? It checked the file, not silver.",
           "Why no contract on the format? Only the header is agreed with the sender."],
 "steps": [
  {"say": "The root cause, by asking why five times. Why were the amounts wrong? The file was in cents. Why were they accepted? Our only amount rules were readable and not negative.", "show": ["i1", "i2"]},
  {"say": "Why didn't the re-run fix silver? The merge keeps rows with the same version. Why did the monitor say OK? It looked at the file, not at silver. And why was there no protection against the format change? Because only the header is agreed with the sender, not the format of each value.", "show": ["i3", "i4", "i5"]},
  {"say": "Notice that no answer is a person's name. A blame free report asks what allowed the error through, because people make mistakes in every system; good systems catch them."},
 ]},
{"type": "table", "section": SR, "title": "The incident report's actions", "cols": ["Action", "Status"], "widths": [9.0, 3.4],
 "rows": [["check that silver agrees with the file (silver_vs_bronze)", "done in 1.4.1"],
          ["runbook: a correction needs restore, then reload", "done"],
          ["quarantine amounts above an agreed maximum", "open: exercise A"],
          ["agree the file format with the sender, and test it on arrival", "open"],
          ["let a correction replace rows with the same version", "open"]],
 "steps": [
  {"say": "Every finding becomes an action with a status. Two are done: the new check, and the runbook, which now says that a correction needs a restore, then a reload. Three are open, including a plausibility rule you'll write as an exercise. The full report is in the chapter's records.", "show": ["r1", "r2", "r3", "r4", "r5"]},
 ]},
]
