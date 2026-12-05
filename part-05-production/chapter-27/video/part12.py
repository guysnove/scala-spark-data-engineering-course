from common import *

SX = "Exercises"; SS = "Summary"

SCENES = [
{"type": "cards", "section": SX, "title": "Guided exercises", "cols": 2,
 "cards": [{"head": "Guided 1 · Classify and own (done together)", "body": "Levels, owners, stewards and tags for every table, written as Scala policy and tested.", "color": "blue"},
           {"head": "Guided 2 · Least privilege, proven (done together)", "body": "Role identities, grants compiled from the policy, and access tested as each role.", "color": "green"},
           {"head": "Guided 3 · Protect and share (done together)", "body": "Masks, a row filter, keyed pseudonyms and small cells; a review and a drift fix.", "color": "orange"},
           {"head": "Guided 4 · Evidence (done together)", "body": "A scanner, lineage, audit logs, Key Vault, retention and table constraints.", "color": "purple"}],
 "steps": [
  {"say": "Time to practise. Four guided exercises, done together in this chapter: classify and own; least privilege, proven; protect and share; and evidence. The exercises file has every step, with what we got when we ran it.", "show": ["c1", "c2", "c3", "c4"]},
 ]},
{"type": "cards", "section": SX, "title": "Independent exercises", "cols": 3,
 "cards": [{"head": "A · An access review", "body": "One SQL query: every grant in claims_prod with the table's classification; flag restricted data readable outside engineering.", "color": "blue"},
           {"head": "B · A new detector", "body": "Teach the scanner Medicare Beneficiary Identifiers, from CMS's format; test-first.", "color": "green"},
           {"head": "C · Retention from tags", "body": "Read each table's retention tag and compute its cutoff date, in SQL.", "color": "orange"}],
 "steps": [
  {"say": "Three independent exercises. A: an access review, in one SQL query: every grant in production, with each table's classification, flagging restricted data readable outside engineering.", "show": ["c1"]},
  {"say": "B: teach the scanner to find Medicare Beneficiary Identifiers, from the format CMS publishes; write the tests first. And C: retention driven by tags: read each table's retention tag and compute its cutoff date. Pause here and try them. The solutions follow.", "show": ["c2", "c3"]},
 ]},
term(SX, "Solution A: the access review", "sol_a", [
  {"say": "Solution A. The information schema joins grants to classification tags. Every grant held by a role, with the table's level. The engineer reads the restricted tables, which is its purpose, so nothing is flagged. But look at ops dot environment: no classification at all. It's a small table from Chapter Twenty Six that our policy never listed, so it was never tagged. A real finding, and exactly what a review is for. Every flagged or unclassified line needs a reason, a tag, or a revoke.", "show": ["l1"]},
 ], label=SQLLAB, width=124),
term(SX, "Solution B: Medicare Beneficiary Identifiers", "sol_b", [
  {"say": "Solution B: eleven characters in a fixed pattern of digits and letters, never using the letters S, L, O, I, B or Z, often shown with two dashes. CMS's own published example matches, with and without dashes; a forbidden letter doesn't; member I Ds still come out as member I Ds. Nine tests pass, including the old detector tests.", "show": ["l1"]},
 ], label=LOCLAB, width=110),
term(SX, "Solution C: retention cutoffs from tags", "sol_c", [
  {"say": "Solution C: every table whose retention tag is in years, with the date before which its rows are due for deletion. A scheduled job uses exactly this, so changing retention means changing a tag, which the policy, the tests and the catalog all see.", "show": ["l1"]},
 ], label=SQLLAB, width=110),
qz(1, "In Unity Catalog, what does a new role identity get by default?", ["read access to its workspace's catalogs", "nothing: access must be granted", "read access to non-restricted tables", "whatever the 'users' group has"], 1,
   "Default deny.", "Question one. What does a new identity get in Unity Catalog, by default?", "B: nothing. To read a table you need USE CATALOG, USE SCHEMA, and SELECT, all granted explicitly."),
qz(2, "Which is a quasi-identifier?", ["a member id", "an email address", "a date of birth", "a phone number"], 2,
   "Harmless alone, revealing together.", "Question two. Which of these is a quasi identifier?", "C: a date of birth. Shared by many people, but combined with a ZIP code and sex it can point to one person. The others identify a person on their own."),
qz(3, "Why a keyed HMAC rather than a plain SHA-256 of the member id?", ["HMAC is faster", "20,000 ids can be hashed and looked up by anyone; without the key, HMAC can't", "SHA-256 is broken", "HMAC is reversible for the owner"], 1,
   "Small spaces are easy to brute-force.", "Question three. Why a keyed H MAC instead of a plain hash of the member I D?", "B: with only twenty thousand possible I Ds, anyone can hash them all. Without the key, an H MAC can't be computed or reversed."),
qz(4, "Our member-level share uses keyed pseudonyms. Under HIPAA Safe Harbor it is…", ["de-identified", "pseudonymised, not de-identified: its codes derive from member ids", "anonymous", "public"], 1,
   "Names can over-promise.", "Question four. Under HIPAA's Safe Harbor method, our member level share is…", "B: pseudonymised, not de identified, because its codes are derived from member I Ds. The review reclassified it as confidential."),
qz(5, "The policy apply only grants. What finds a stale grant?", ["the unit tests", "the scanner", "a drift check comparing wanted and held grants", "the audit logs"], 2,
   "Applying adds; drift detection takes away.", "Question five. Applying the policy only ever grants. What found the stale grant?", "C: the drift check, which compares the grants the policy wants with the grants Unity Catalog holds, and revokes extras with fix mode."),
qz(6, "Why can't a table with column masks also have CHECK constraints here?", ["it's bad practice", "Unity Catalog doesn't support the combination; we found it on the first apply", "constraints are slower", "masks replace constraints"], 1,
   "A lesson becomes a rule.", "Question six. Why doesn't the members table have CHECK constraints?", "B: Unity Catalog refused to combine column masks with CHECK constraints. The rules moved into the writing job, and the policy now has a rule against the combination."),
qz(7, "Where do our Databricks audit events go?", ["the data lake", "a separate storage account, readable but not changeable by the platform team", "the cluster logs", "system tables"], 1,
   "Keep logs away from the data and the audited.", "Question seven. Where do our audit events go?", "B: a separate storage account, through an Azure diagnostic setting, with a 365 day lifecycle rule and read only access for the platform team."),
qz(8, "An engineer inserts a negative amount in dev, bypassing the pipeline. What stops it?", ["the quarantine", "the CHECK constraint on the table", "the column mask", "nothing"], 1,
   "Rules in the table can't be skipped.", "Question eight. An engineer inserts a negative amount in dev, outside the pipeline. What stops it?", "B: the CHECK constraint on silver claims. Delta enforces it on every write, whoever writes, with whatever tool."),
{"type": "bullets", "section": SS, "title": "Summary", "numbered": False,
 "items": ["Governance = decisions, people, controls and evidence", "Classify every table; owners and stewards for each",
           "Policy as code: rules and tests; compiled to SQL; idempotent", "Default deny; least-privilege roles, tested as each role",
           "Masks and row filters at query time; pseudonyms and small cells for sharing", "Scan for untagged sensitive data; lineage is automatic",
           "Audit logs kept apart and read; secrets in Key Vault; TLS and encryption checked", "Retention and quality rules enforced where data lives; drift checked"],
 "steps": [
  {"say": "To sum up. Governance is decisions, people, controls and evidence. Classify every table, and give each one an owner and a steward.", "show": ["i1", "i2"]},
  {"say": "Write the policy as code, with rules and tests, compiled to idempotent SQL. Start from default deny, and grant least privilege roles; then prove it, by testing as each role.", "show": ["i3", "i4"]},
  {"say": "Mask and filter at query time; for sharing, use keyed pseudonyms and suppress small cells, and be precise about what is and isn't de identified. Scan for sensitive data nobody tagged; lineage comes for free.", "show": ["i5", "i6"]},
  {"say": "Keep audit logs apart, and read them. Keep secrets in a vault, and check encryption rather than assume it. Enforce retention and quality rules where the data lives, and check for drift.", "show": ["i7", "i8"]},
 ]},
{"type": "statement", "section": SS, "title": "Next: Chapter 28",
 "text": "CI/CD, infrastructure as code, and production deployment: build, test and deploy the pipeline and this policy automatically.",
 "sub": "Same subscription, same workspace: every change goes through tests and review before it reaches production.",
 "steps": [
  {"say": "That's Chapter Twenty Seven. Next, Chapter Twenty Eight: continuous integration and deployment, and infrastructure as code. Everything we've run by hand, the build, the tests, the deploy, and this governance policy, runs automatically on every change, and reaches production only after tests and review. Thank you for watching. See you in Chapter Twenty Eight.", "show": ["s", "sub"]},
 ]},
]
