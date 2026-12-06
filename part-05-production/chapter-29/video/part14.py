from common import *

SS = "Summary"

SCENES = [
{"type": "bullets", "section": SS, "title": "Summary", "numbered": False,
 "items": ["A green job can deliver wrong data: monitor the data itself", "Structured logs and Spark metrics, kept as tables",
           "SLOs as code: pure, tested checks; critical fails the run", "Detect, contain, diagnose with queries, recover, verify, report",
           "Retries for blips; repairs need the right parameters", "Restore + reload when a re-run can't correct",
           "Cold vs warm: compare like with like", "Read cost from the bill; the warehouse was 89%"],
 "steps": [
  {"say": "To sum up. A green job can deliver wrong data, so monitor the data itself: freshness, volume, distribution, schema, and lineage. Keep structured logs and Spark's metrics as tables you can query.", "show": ["i1", "i2"]},
  {"say": "Write objectives as code, as pure functions with tests, and let a critical failure fail the run. In an incident: detect, contain, diagnose with queries, recover, verify, and write a blame free report.", "show": ["i3", "i4"]},
  {"say": "Retries are for blips, and a repair needs the right parameters. When a re-run can't correct the data, restore, then reload. Compare like with like before you call something a regression. And read the cost from the bill: ours held a surprise.", "show": ["i5", "i6", "i7", "i8"]},
 ]},
{"type": "statement", "section": SS, "title": "Next: Chapter 30",
 "text": "The capstone: an enterprise healthcare claims processing and analytics platform, end to end.",
 "sub": "Everything from Chapters 1–29, integrated and validated: new, invalid, duplicate, updated and late records; a failed job, a retry, a full reprocessing, a slow operation, and a deployment to another environment.",
 "steps": [
  {"say": "That's Chapter Twenty Nine. Next, the last chapter: the capstone. We bring together everything from the course into one enterprise healthcare claims platform, and we put it through ten tests: a new file, an invalid record, a duplicate file, an updated claim, a late record, a failed job, a retry, a full reprocessing, a slow Spark operation, and a deployment to another environment. Thank you for watching. See you in Chapter Thirty.", "show": ["s", "sub"]},
 ]},
]
