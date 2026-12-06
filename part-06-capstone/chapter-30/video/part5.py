from common import *

SD = "Tests 1, 2, 4, 5: a new day"

SCENES = [
term(SD, "Run A: day 6, and two failures we didn't plan", "runA", [
  {"say": "Run A: the daily job for the sixth of November, in dev. The gzipped clearinghouse file and the portal's JSON file had landed. And look at the first attempts. Enrollment and ingest both failed before running a single line of code, after almost three minutes waiting for a cluster.", "show": ["l1"]},
  {"say": "Enrollment has a retry, and its second attempt succeeded. Ingest has none. The first repair failed again, differently. The second repair, on a fixed version, succeeded. Two different failures, both real. Let's read them."},
 ], label=SCNLAB, width=124),
term(SD, "Why", "runA_err", [
  {"say": "The first: Azure refused to create the machine. Quota exceeded: this subscription may use four CPU cores in the region, and four were in use, by QA's deployment run, which was running at the same moment. A free subscription has room for exactly one cluster at a time. That's capacity planning, learned the hard way: our CI and our daily job compete for the same four cores.", "show": ["l1"]},
  {"say": "The second, after the quota freed up: the ingest step couldn't open the storage account. My first version listed and fingerprinted files with Hadoop's file system API. On a Unity Catalog cluster, only Spark's own readers receive the storage credentials; that API gets none. Tests passed locally, because a laptop has no Unity Catalog. Only the real cloud found it."},
 ], label=SCNLAB, width=150),
{"type": "compare", "section": SD, "title": "Two failures, two different fixes",
 "left": {"head": "Quota: a capacity problem", "color": "orange", "items": ["nothing wrong with the code", "a retry, a little later, succeeds", "enrollment's retry did exactly that", "lasting fix: run one cluster at a time, or more quota"]},
 "right": {"head": "Credentials: a bug", "color": "blue", "items": ["a retry fails the same way", "fixed in code: Spark's binaryFile reader", "a new version, 2.0.1, never 2.0.0 again", "through CI to dev and QA, then repair"]},
 "steps": [
  {"say": "Two failures that look alike in a run list, and need opposite answers. The quota was a capacity problem: nothing wrong with the code, and a retry a little later succeeds. That's exactly what the enrollment task's retry did.", "show": ["L"]},
  {"say": "The credentials failure was a bug: retrying fails identically. It needed a code fix, the binary file reader you saw earlier, released as two point zero point one through CI to dev and QA. Then the failed run was repaired, passing the day explicitly, as Chapter Twenty Nine taught us.", "show": ["R"]},
 ]},
term(SD, "Test 1: new files", "day6_files", [
  {"say": "Then test one: new input files. The file log shows both files loaded: three hundred thousand rows from the compressed CSV, two thousand and three from the portal's JSON, each with its fingerprint. And bronze has both, each row labelled with its source system and its file.", "show": ["l1"]},
 ], label=SCNLAB, width=124),
term(SD, "Test 2: an invalid record", "day6_invalid", [
  {"say": "Test two: an invalid record. Claim C nine followed by seven digits ending in one, sent by the portal with a negative amount. It's in quarantine, with the rule it broke, bad amount, and the file it came from. The rest of the file loaded normally: one bad record never stops the good ones.", "show": ["l1"]},
 ], label=SCNLAB, width=124),
term(SD, "Test 4: an updated transaction", "day6_update", [
  {"say": "Test four: an update. Claim C zero zero zero zero zero one two three was loaded on the first of November, version one, eleven hundred and forty dollars. The portal sent version nine, corrected to seven hundred seventy seven dollars seventy seven. Silver holds version nine, the latest. And the history table holds both versions, with the day each one arrived. Nothing was lost.", "show": ["l1"]},
 ], label=SCNLAB, width=124),
term(SD, "Test 5: a late-arriving record", "day6_late", [
  {"say": "Test five: a late arrival. Claim C nine, ending in two: care on the fifteenth of August, sent on the sixth of November. It's in silver with its real service date, so every report counts it in August, where it belongs, not in November when it arrived. Because gold is recomputed from silver, August's totals simply grew.", "show": ["l1"]},
 ], label=SCNLAB, width=124),
term(SD, "How each day went: gold.ops_daily", "opsdaily", [
  {"say": "And the operations table shows the day at a glance: rows read, files loaded, duplicates, rejected files, quarantine rate. Late arrivals: about sixty thousand rows a day, twenty percent of claims, had care more than sixty days earlier. That's normal for this feed, and exactly the kind of number to watch: exercise B turns it into an alert.", "show": ["l1"]},
 ], label=SQLLAB, width=124),
]
