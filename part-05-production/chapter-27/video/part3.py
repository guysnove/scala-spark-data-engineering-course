from common import *

SP = "Governance as code"

SCENES = [
{"type": "flow", "section": SP, "title": "Governance as code: one source, tested, applied", "grid": [5, 1], "box_w": 270, "box_h": 150,
 "nodes": [{"id": "p", "label": "Policy.scala", "sub": "owners, levels, tags, masks, access", "pos": [0, 0], "color": "blue"},
           {"id": "r", "label": "Rules + tests", "sub": "sbt test: no unmasked identifier, no leak…", "pos": [1, 0], "color": "green"},
           {"id": "s", "label": "gov.Render", "sub": "compiles to Unity Catalog SQL", "pos": [2, 0], "color": "purple"},
           {"id": "a", "label": "40-governance.sh", "sub": "applies it, idempotently", "pos": [3, 0], "color": "orange"},
           {"id": "u", "label": "Unity Catalog", "sub": "tags, masks, grants, constraints", "pos": [4, 0], "color": "gray"}],
 "edges": [["p", "r", ""], ["r", "s", ""], ["s", "a", ""], ["a", "u", ""]],
 "steps": [
  {"say": "How we'll build the controls. Not by clicking in a user interface, and not with a spreadsheet of who has what. The policy is Scala code: owners, levels, tags, masks, and access, in one file, reviewed like any other change.", "show": ["p"]},
  {"say": "Rules check the policy, in unit tests: no direct identifier without a mask, no analyst access to member level data, and so on. A renderer compiles the policy to Unity Catalog SQL, and a script applies it. Every statement is idempotent: run it twice, nothing changes. If someone changes access by hand, the next run puts it back.", "show": ["r", "s", "a", "u", "e1", "e2", "e3", "e4"]},
 ]},
vs(SP, "The vocabulary: levels, columns, tables", {"s1": "c_levels"}, [
  {"say": "The policy's vocabulary. A Level: the four classification levels, each with its tag. A column, Col, can be marked as personal data, direct or quasi, and as health information, and can name a mask.", "show": ["s1", "b1", "b2"]},
  {"say": "A Table has a comment, a level, an owner, a steward and a retention period, its columns, and optionally a row filter and data quality checks. Case classes, so the compiler checks every field is there.", "show": ["b3"]},
 ], {"b1": ("pl_levels", "four levels"), "b2": ("pl_col", "per column: PII, PHI, mask"), "b3": ("pl_table", "owner, steward, retention")}),
vs(SP, "The members table, described once", {"s1": "c_members"}, [
  {"say": "The members table in the policy. Restricted; owned by the data owner; stewarded by member services; kept seven years after coverage ends. Names, phone and email are direct identifiers with masks; birth date and ZIP are quasi identifiers with their own masks. And a row filter on the restricted column.", "show": ["s1", "b1"]},
  {"say": "Above it, silver claims with two data quality checks: amounts are never negative, and the status is one of four values. These become constraints that Delta enforces on every write.", "show": ["b2"]},
 ], {"b1": ("pl_members", "restricted, masked, filtered"), "b2": ("pl_claims_checks", "quality checks")}),
vs(SP, "Roles, each with a purpose", {"s1": "c_roles_pol"}, [
  {"say": "Three roles, each with a purpose written down: the engineer builds and fixes the pipeline; the analyst does reporting from an aggregate share; the auditor oversees, with metadata and logs but no claim or member data. Writing the purpose down is what makes minimum necessary checkable: access that doesn't serve the purpose doesn't belong.", "show": ["s1", "b1"]},
 ], {"b1": ("pl_roles", "roles with a purpose")}),
vs(SP, "Access, per environment", {"s1": "c_access"}, [
  {"say": "And access per environment. In dev, the engineer may read and modify everything. In prod, the engineer only reads; only the pipeline writes. The analyst gets one table, the aggregate share; the comment records why, after a review we'll see later. The auditor gets the ops schema, plus browse: seeing what exists, without reading it.", "show": ["s1", "b1"]},
 ], {"b1": ("pl_access", "dev ≠ prod")}),
vs(SP, "Rules every policy change must keep", {"s1": "c_rules"}, [
  {"say": "The rules. A direct identifier without a mask is a violation. An analyst who can read a confidential or restricted table is a violation.", "show": ["s1", "b1", "b2"]},
  {"say": "Write access in prod for anyone but the pipeline is a violation. And the last rule was added during this chapter, after the first real apply failed: a table can't have both column masks and CHECK constraints. More on that in a moment.", "show": ["b3", "b4"]},
 ], {"b1": ("ru_direct", "unmasked identifier"), "b2": ("ru_analyst", "analyst leak"), "b3": ("ru_prod", "prod writes"), "b4": ("ru_masks", "found on first apply")}),
term(SP, "The tests: rules kept, and violations caught", "tests", [
  {"say": "The governance tests. The policy keeps every rule. And each rule is proven to catch its violation: remove the phone mask, give analysts gold, give engineers write access in prod, combine masks and constraints; each produces exactly the expected message. Plus tests of the SQL compiler, the detectors, and the pseudonyms we'll meet later.", "show": ["l1"]},
 ], label=LOCLAB, width=100),
term(SP, "Compiled to Unity Catalog SQL", "render", [
  {"say": "The renderer compiles the policy for production: ninety nine statements. A few of them: a mask function for phone numbers, a table comment, column tags, a CHECK constraint, a column mask, the row filter, and the analyst's grant on the share schema. The analyst's application I D is shown with its role name, for readability.", "show": ["l1"]},
 ], label=LOCLAB, width=124),
term(SP, "Applied, and applied again: nothing changes", "apply", [
  {"say": "Applying it. This is a later run, during the recording: all ninety nine statements succeed and nothing changes, because each one sets a state rather than adding to it. At the end, a drift check, which we'll meet shortly, finds nothing. The first real run, earlier, is where we learned something.", "show": ["l1"]},
 ], width=124),
{"type": "statement", "section": SP, "title": "What the first apply taught us",
 "text": "Unity Catalog refused: column masks are not supported on a table with CHECK constraints.",
 "sub": "COLUMN_MASKS_FEATURE_NOT_SUPPORTED.CHECK_CONSTRAINT on silver.members. Fix: the members table's rules moved into the job that writes it, and a new policy rule makes the combination a test failure, so nobody hits it again.",
 "steps": [
  {"say": "The first real apply failed, on the members table. Unity Catalog refused to set a column mask, because the table had CHECK constraints: that combination isn't supported. We had planned two constraints on members.", "show": ["s"]},
  {"say": "The fix had two parts. The members table's rules moved into the job that writes the table, which now refuses to write a row that breaks them. And a new rule in the policy makes the combination a test failure. That's the value of governance as code: a lesson learned once becomes a check that runs forever.", "show": ["sub"]},
 ]},
]
