from common import *

SU = "Auditing"

SCENES = [
{"type": "cards", "section": SU, "title": "Auditing: who did what, when", "cols": 2,
 "cards": [{"head": "What to record", "body": "Every read, write, grant, secret access and login: who, what, when, from where, and whether it was allowed.", "color": "blue"},
           {"head": "Where to keep it", "body": "Away from the data and from the people being audited. Readable by few; changeable by nobody.", "color": "green"},
           {"head": "How long", "body": "As long as policy and law require. Ours: 365 days, deleted automatically after that.", "color": "orange"},
           {"head": "Who looks", "body": "A log nobody reads protects nobody. Review denied access and unusual reads regularly.", "color": "purple"}],
 "steps": [
  {"say": "Auditing: a record of who did what, and when. What to record: every read, write, grant, secret access and login, with the identity, the object, the time, the source address, and whether it was allowed.", "show": ["c1"]},
  {"say": "Where to keep it: away from the data, and away from the people being audited, so nobody can quietly delete their own traces. How long: as policy and law require. And the part most often forgotten: somebody has to look. A log nobody reads protects nobody.", "show": ["c2", "c3", "c4"]},
 ]},
term(SU, "Audit logs to a separate storage account", "audit_setup", [
  {"say": "Our setup. Databricks' audit events go, through an Azure diagnostic setting, to a separate storage account used for nothing else. Nine event categories, including Unity Catalog, Databricks SQL, and secrets. A lifecycle rule deletes logs after three hundred and sixty five days. And the platform team's identity gets Storage Blob Data Reader: it can read the logs, but not change or delete them.", "show": ["l1"]},
 ], width=124),
term(SU, "Reading the audit trail: every refusal", "audit", [
  {"say": "And reading them. A small script downloads the hourly log files and prints the events for our three roles, filtered to refusals. Here are the tests from this chapter, as the audit trail saw them, each one twice, because we ran the tests again while recording. The analyst refused on gold, and on silver, with the reason and the time to the second. The engineer refused, with no MODIFY, when it tried to delete in production. And both refused when they tried to read the pseudonymisation key.", "show": ["l1"]},
  {"say": "Each event names the identity, the action, the object, and a status code: four hundred and three for forbidden. One honest gap: the auditor's refused read of silver isn't in this list; the warehouse refused it, but no refusal event for it appears in the categories we collect. Knowing what your audit trail does not record matters as much as what it does. In a real company, a weekly review of refusals finds two kinds of problem: people who need access they don't have, and people trying to reach data they shouldn't."},
 ], width=124),
{"type": "compare", "section": SU, "title": "Two ways to get Databricks audit events",
 "left": {"head": "Azure diagnostic settings (what we use)", "color": "green", "items": ["events as JSON files in a storage account", "set up by the resource group's owner", "keep and protect them like any blob", "query with a script, or load into a table"]},
 "right": {"head": "System tables (documented only)", "color": "orange", "items": ["system.access.audit: query with SQL", "lineage, billing, query history too", "enabling them needs an account admin", "the normal choice in a company"]},
 "steps": [
  {"say": "There are two ways to get these events. Azure diagnostic settings, what we used: J SON files in a storage account, set up by whoever owns the resource group, which is us.", "show": ["L"]},
  {"say": "The other way is Databricks system tables: system dot access dot audit, plus tables for lineage, billing and query history, all queryable with SQL. In a company, that's the normal choice. Enabling them needs an account administrator, which our deploy identity isn't; we tried, and the request was refused. So in this course they're documented, not shown.", "show": ["R"]},
 ]},
]
