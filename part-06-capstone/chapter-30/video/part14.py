from common import *

SS = "Summary"

SCENES = [
{"type": "bullets", "section": SS, "title": "The capstone, in eight lines", "numbered": False,
 "items": ["Sources are configuration; readers, tracking and validation are generic", "Every file fingerprinted, validated and logged: load, duplicate or reject",
           "Bronze keeps everything; silver the truth; history never overwrites", "Gold prices each claim by the plan valid on its date",
           "Failures: capacity needs a retry, a bug needs a fix, data needs a repair", "Full reprocessing proves itself: before = after",
           "Measure, then tune: partitions, broadcast, built-ins, cache", "Ship through CI/CD, to production, with approval"],
 "steps": [
  {"say": "The capstone in eight lines. Sources are configuration; reading, tracking and validation are generic. Every file is fingerprinted, validated and logged, then loaded, marked duplicate, or rejected.", "show": ["i1", "i2"]},
  {"say": "Bronze keeps everything as received; silver keeps the truth; history never overwrites. Gold prices each claim by the plan valid on its date.", "show": ["i3", "i4"]},
  {"say": "Failures differ: capacity needs a retry, a bug needs a fix and a new version, bad data needs a repair. Reprocessing proves itself. Measure before you tune. And ship through CI and CD, to production, with a person's approval.", "show": ["i5", "i6", "i7", "i8"]},
 ]},
{"type": "bullets", "section": SS, "title": "The course, from the beginning", "numbered": False,
 "items": ["Part I: Scala, from your first program to a tested application", "Part II: Spark, DataFrames, Spark SQL and Delta Lake",
           "Part III: modelling, ingestion, quality, pipelines, orchestration, frameworks", "Part IV: Spark internals, performance, Kafka and streaming",
           "Part V: testing, Azure Databricks, governance, CI/CD, operations", "Part VI: one platform, ten tests, in production"],
 "steps": [
  {"say": "And the course, from the beginning. You started with what a computer is and your first Scala program, and built a tested Scala application. Then Spark: distributed data, DataFrames, Spark SQL and Delta Lake.", "show": ["i1", "i2"]},
  {"say": "Then enterprise data engineering: models, ingestion, data quality, pipelines, orchestration, reusable frameworks. Spark's internals, performance, Kafka and streaming. Then production: tests, the cloud, governance, automated deployment and operations. And now one platform that uses all of it, tested ten ways, in production.", "show": ["i3", "i4", "i5", "i6"]},
 ]},
{"type": "statement", "section": SS, "title": "Thank you",
 "text": "You can build, test, deploy and run a production data platform in Scala and Spark, and you've seen every step of it run for real.",
 "sub": "Every chapter's code, records and verification notes are in the repository. Keep the habits: measure, label what's real, verify the data, not just the job.",
 "steps": [
  {"say": "That's the end of the course. You can build, test, deploy and operate a production data platform in Scala and Spark, and you've seen every step run for real, including the mistakes and how they were found. Every chapter's code, records and verification notes are in the repository. Keep the habits that matter more than any tool: measure instead of guessing, say clearly what's real, and verify the data, not just the job. Thank you for learning with me.", "show": ["s", "sub"]},
 ]},
]
