from common import *

SX = "Compliance and enterprise scale"

SCENES = [
{"type": "table", "section": SX, "title": "Compliance fundamentals (concepts, not legal advice)", "cols": ["Framework", "Applies to", "What it asks of a data platform"], "widths": [2.4, 3.8, 6.2],
 "rows": [["HIPAA Privacy Rule", "US health plans, providers, their business associates", "minimum necessary use; de-identification standards; individuals' rights"],
          ["HIPAA Security Rule", "the same, for electronic PHI", "risk analysis; access control; audit controls; integrity; transmission security"],
          ["HIPAA Breach Notification", "the same", "notify affected people, HHS, sometimes the media, after a breach"],
          ["GDPR / state privacy laws", "personal data of EU residents / US state residents", "lawful purpose, minimisation, retention limits, access and deletion requests"],
          ["SOC 2", "service organisations (a voluntary audit)", "evidence that security controls exist and operate over time"]],
 "steps": [
  {"say": "Compliance fundamentals. These are concepts for engineers, not legal advice. For a US health plan, HIPAA is central. The Privacy Rule: use the minimum necessary, standards for de identification, individuals' rights. The Security Rule, for electronic P H I: a risk analysis, access control, audit controls, integrity, and secure transmission.", "show": ["r1", "r2"]},
  {"say": "The Breach Notification Rule says who must be told after a breach. Privacy laws like GDPR, and US state laws, add purpose, minimisation, retention limits, and people's right to see or delete their data. And SOC two is an audit that asks for evidence that controls exist and operate over time.", "show": ["r3", "r4", "r5"]},
  {"say": "Notice how many of these map onto what we built. Access control: grants and masks. Audit controls: the audit logs. Integrity: constraints. Transmission security: TLS. Minimisation: masks, the aggregate share, retention. And evidence: tests, scans, logs. Compliance is mostly governance, done consistently and provably."},
 ]},
{"type": "cards", "section": SX, "title": "Governance at enterprise scale", "cols": 3,
 "cards": [{"head": "Identity", "body": "Entra ID groups, synced by SCIM; access requested and approved in a workflow; reviewed quarterly.", "color": "blue"},
           {"head": "Structure", "body": "Catalogs per domain and environment; owners per domain (data mesh); a shared classification standard.", "color": "green"},
           {"head": "Policy by tag", "body": "Masks and filters attached to tags instead of tables: tag a new column PII and it's masked everywhere.", "color": "orange"},
           {"head": "Platform", "body": "Account admins; system tables for audit, lineage, billing; workspaces bound to catalogs.", "color": "purple"},
           {"head": "Automation", "body": "Policy as code in CI (Ch. 28); scanners on every new table; drift checks on a schedule.", "color": "gray"},
           {"head": "People", "body": "A data governance council, stewards with time to do it, training. Tools don't replace accountability.", "color": "blue"}],
 "steps": [
  {"say": "What changes at enterprise scale. Identity: Entra I D groups synced to Databricks, access requested and approved through a workflow, and reviewed every quarter. Structure: catalogs per business domain and environment, with owners per domain, the idea behind data mesh, and one shared classification standard.", "show": ["c1", "c2"]},
  {"say": "Policy by tag: instead of attaching a mask to each column, attach it to a tag, so a new column tagged P I I is masked everywhere, automatically. Databricks offers tag based policies for this; we used per column masks. And the platform: account administrators, system tables for audit, lineage and billing, and workspaces bound to the catalogs they may see.", "show": ["c3", "c4"]},
  {"say": "Automation: policy as code running in continuous integration, which is Chapter Twenty Eight; scanners on every new table; drift checks on a schedule. And people: a governance council, stewards who actually have time for it, and training. Tools don't replace accountability.", "show": ["c5", "c6"]},
 ]},
{"type": "table", "section": SX, "title": "What this chapter did, and didn't", "cols": ["Performed for real", "Documented only (and why)"], "widths": [6.2, 6.2],
 "rows": [["policy as code, rules, tests; 99 statements applied in prod", "account-level groups (need an account admin)"],
          ["role identities; access tested as each role; drift check", "system tables for audit and lineage (account admin)"],
          ["masks, row filter, constraints; pseudonyms; small cells", "tag-based (ABAC) policies; customer-managed keys"],
          ["scanner job (failed, then passed); lineage API", "infrastructure encryption (only at creation)"],
          ["Key Vault scope; audit logs; retention rules", "a legal review: concepts only, not legal advice"]],
 "steps": [
  {"say": "As in every cloud chapter, what we did and didn't. Performed for real: the policy as code with its rules and tests, applied to production; the role identities and every access test; masks, the row filter, constraints, pseudonyms and small cells; the scanner job; lineage; Key Vault; audit logs; and retention rules.", "show": ["r1", "r2", "r3", "r4", "r5"]},
  {"say": "Documented only: anything that needs an account administrator, which is groups and system tables; tag based policies and customer managed keys; infrastructure encryption, which can only be chosen when an account is created; and, of course, legal advice."},
 ]},
]
