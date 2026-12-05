from common import *

SL = "Metadata, scanning and lineage"

SCENES = [
term(SL, "Metadata: every table classified and owned", "table_tags", [
  {"say": "Metadata management: information about the data, kept where people and tools can find it. Every table now carries tags: its classification, its steward, its retention period. Because they're in Unity Catalog's information schema, a query can answer questions like: which restricted tables are kept longer than five years?", "show": ["l1"]},
 ], label=SQLLAB, width=124),
term(SL, "…and every sensitive column tagged", "col_tags", [
  {"say": "And column tags: which columns hold personal data, direct, quasi, or a pseudonym, and which hold health information. Tags are how tools find sensitive data without guessing: a data catalog, a scanner, or a policy that masks everything tagged P I I.", "show": ["l1"]},
 ], label=SQLLAB, width=124),
term(SL, "Comments: meaning, for humans", "describe", [
  {"say": "And comments, for humans: what each column means. The steward owns these words. A good comment saves an analyst an afternoon of guessing what restricted means, or whether paid includes denied claims.", "show": ["l1"]},
 ], label=SQLLAB, width=124),
vs(SL, "A scanner for sensitive data nobody tagged", {"s1": "c_scanner"}, [
  {"say": "Tags are only as good as the people who add them. So we check. The scanner is a Scala job. First it reads the tags from the information schema: which columns are already known to be sensitive.", "show": ["s1", "b1"]},
  {"say": "Then it samples five hundred rows of every column of every claims table, and asks the detectors what each column looks like: emails, phone numbers, ZIP codes, member I Ds; or names and birth dates, recognised by the column name. Each column gets a verdict.", "show": ["b2"]},
  {"say": "And if any sensitive looking column isn't tagged, the task fails, loudly. Untagged sensitive data is a governance bug, and it should break the build like any other bug.", "show": ["b3"]},
 ], {"b1": ("sc_tags", "what's tagged"), "b2": ("sc_sample", "sample + detect"), "b3": ("sc_fail", "fail on gaps")}),
vs(SL, "The detectors: pure functions, unit-tested", {"s1": "c_detect"}, [
  {"say": "The detectors are pure functions, so they're unit tested without Spark. Regular expressions for the shapes of values. A column is flagged when at least eighty per cent of its non empty samples match, so one stray phone number in a notes field doesn't trigger it. Column names are the fallback, for names and dates of birth, which have no reliable shape.", "show": ["s1", "b1", "b2"]},
 ], {"b1": ("de_patterns", "value shapes"), "b2": ("de_classify", "80% rule + names")}),
vs(SL, "The governance job", {"s1": "c_job"}, [
  {"say": "The governance job: make the members, build the share, then scan. And the pseudonymisation key reaches the cluster as a secret reference, from a scope backed by Azure Key Vault. We'll look at that in the secrets section.", "show": ["s1", "b1", "b2"]},
 ], {"b1": ("jb_tasks", "members → share → scan"), "b2": ("jb_kv", "key from Key Vault")}),
term(SL, "The first run: the scan fails, as it should", "gov_runs", [
  {"say": "The job's real runs. The first: making the members took most of the time, because the cluster took over nine minutes to start; then the share; then the scan failed. That run happened before the policy was applied, so nothing was tagged yet.", "show": ["l1"]},
  {"say": "After applying the policy, we repaired the run: Databricks re ran only the failed task. It started a new cluster, which again took over nine minutes; the scan itself took about a minute and a half. Cluster start up dominates short jobs; Chapter Twenty Nine looks at that cost."},
 ], width=110),
term(SL, "Scan 1: eleven sensitive columns, none tagged", "scan1", [
  {"say": "The first scan's findings. Eleven sensitive columns, zero tagged: member I Ds in five tables, and six identifiers in members. The task failed with a list of exactly what to fix.", "show": ["l1"]},
 ], width=124),
term(SL, "Scan 2, after the policy: all tagged", "scan2", [
  {"say": "The repaired run, after the policy was applied: every sensitive column tagged, zero gaps, task green. Notice the scanner and the policy agree without knowing about each other: one reads the data, the other was written by people. When they disagree, someone has to look.", "show": ["l1"]},
 ], width=124),
term(SL, "Lineage: where gold comes from, and what uses it", "lineage", [
  {"say": "Data lineage: where data comes from and where it goes. Unity Catalog records it automatically whenever a job, notebook or query reads and writes tables. We never configured anything. Gold is built from silver claims by the production pipeline; it's used by the governance job to build both share tables, and by a notebook.", "show": ["l1"]},
 ], width=124),
term(SL, "Column lineage", "lineage_col", [
  {"say": "And down to columns. Paid, in the aggregate share, comes from paid in gold; and paid in gold comes from two columns in silver: amount and status, because only PAID claims count. Lineage answers the questions governance asks: if this column is wrong, what else is wrong? If this source is sensitive, where did it spread?", "show": ["l1"]},
 ], width=124),
]
