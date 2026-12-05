from common import *

SA = "Access control"

SCENES = [
{"type": "flow", "section": SA, "title": "Unity Catalog: what can be secured", "grid": [4, 2], "box_w": 300, "box_h": 140,
 "nodes": [{"id": "m", "label": "metastore", "sub": "one per region: metastore_azure_eastus2", "pos": [0, 0], "color": "gray"},
           {"id": "c", "label": "catalog", "sub": "claims_dev, claims_prod", "pos": [1, 0], "color": "blue"},
           {"id": "s", "label": "schema", "sub": "bronze, silver, gold, share, ops, gov", "pos": [2, 0], "color": "purple"},
           {"id": "t", "label": "table / view", "sub": "silver.members…", "pos": [3, 0], "color": "green"},
           {"id": "f", "label": "function", "sub": "gov.mask_phone…", "pos": [3, 1], "color": "orange"},
           {"id": "v", "label": "volume", "sub": "ops.artifacts, ops.logs", "pos": [2, 1], "color": "orange"}],
 "edges": [["m", "c", ""], ["c", "s", ""], ["s", "t", ""], ["s", "f", ""], ["c", "v", ""]],
 "steps": [
  {"say": "Access control in Unity Catalog follows the object hierarchy. One metastore per region holds catalogs; ours are claims dev and claims prod. Catalogs hold schemas, and schemas hold tables, views, functions and volumes.", "show": ["m", "c", "s", "t", "f", "v", "e1", "e2", "e3", "e4", "e5"]},
  {"say": "To read a table you need three privileges: USE CATALOG on its catalog, USE SCHEMA on its schema, and SELECT on the table or on the whole schema. Missing any one, and the answer is no. Grants made on a schema apply to every table in it, including tables created later."},
 ]},
{"type": "table", "section": SA, "title": "The privileges we use", "cols": ["Privilege", "Allows", "Given to"], "widths": [2.6, 5.6, 4.0],
 "rows": [["USE CATALOG / USE SCHEMA", "enter the container (needed for anything inside)", "every role, where it has access"],
          ["SELECT", "read rows of a table or view", "engineer (prod read), analyst (share), auditor (ops)"],
          ["MODIFY", "insert, update, delete rows", "engineer, in dev only"],
          ["BROWSE", "see that objects exist, and their metadata; no data", "auditor"],
          ["owner", "everything, including granting", "the data owner (pipeline identity)"]],
 "steps": [
  {"say": "The privileges we use. USE CATALOG and USE SCHEMA let you enter a container. SELECT reads rows. MODIFY inserts, updates and deletes; only the engineer has it, and only in dev.", "show": ["r1", "r2", "r3"]},
  {"say": "BROWSE lets you see that objects exist, with their names, comments and tags, without reading any data: exactly what an auditor needs. And the owner can do everything, including granting. Notice what's not here: nobody but the owner has ALL PRIVILEGES in production.", "show": ["r4", "r5"]},
 ]},
{"type": "compare", "section": SA, "title": "Roles: groups in a company, stand-ins here",
 "left": {"head": "In a company", "color": "blue", "items": ["roles are groups in Microsoft Entra ID", "synced to the Databricks account (SCIM)", "people join and leave groups; grants stay put", "grants never name a person"]},
 "right": {"head": "In this course (labelled)", "color": "orange", "items": ["account groups need an account admin", "our deploy identity is deliberately not one", "so each role is one service principal", "same grants; a group would replace it 1:1"]},
 "steps": [
  {"say": "Who receives the grants. In a company, roles are groups in Microsoft Entra I D, synchronised to the Databricks account. People join and leave groups, and the grants never change; and a grant should never name a person.", "show": ["L"]},
  {"say": "In this course, one honest difference. Creating account level groups needs an account administrator, and our deploy identity is deliberately not one: it can only touch our resource group and our workspace. So each role has one stand in identity, a service principal, that we can log in as. The grants are the same; in a real company, a group would replace each one, one for one.", "show": ["R"]},
 ]},
vs(SA, "Creating the role identities", {"s1": "c_roles"}, [
  {"say": "The roles script. The comment says why service principals. It creates each one in the workspace, which also registers it in the account, so Unity Catalog can grant to it.", "show": ["s1", "b1", "b2"]},
  {"say": "And it gives each one a single entitlement: Databricks SQL access. Not cluster creation, not workspace admin. Least privilege starts with what an identity can do in the workspace at all.", "show": ["b3"]},
 ], {"b1": ("ro_why", "why service principals"), "b2": ("ro_create", "created once"), "b3": ("ro_entitle", "SQL access only")}),
term(SA, "The roles, and what they may use", "roles", [
  {"say": "Running it again: the three roles exist, with their application I Ds. Each may use the SQL warehouse, which means run queries on it, not manage or stop it. The admins group manages it; and every workspace user may use it, which is Databricks' default.", "show": ["l1"]},
 ], width=110),
vs(SA, "Testing as a role: a short-lived credential", {"s1": "c_sql_as"}, [
  {"say": "To test access, we have to be the role. This helper asks Databricks for an OAuth secret for the role's service principal, valid for one hour, keeps it in a git ignored folder with owner only permissions, and never prints it.", "show": ["s1", "b1"]},
  {"say": "Then it runs the query with that identity. Short lived credentials are a governance control in their own right: a secret that expires in an hour is far less dangerous than one that never does.", "show": ["b2"]},
 ], {"b1": ("sa_secret", "1-hour OAuth secret"), "b2": ("sa_run", "run as the role")}),
term(SA, "The grants on the share schema", "grants", [
  {"say": "The grants Unity Catalog now holds on the share schema: the analyst may use it, to reach the one table it's allowed. Grants live on the objects themselves, so Unity Catalog is the authoritative answer to who can read this, not a spreadsheet.", "show": ["l1"]},
 ], label=SQLLAB, width=110),
term(SA, "Analyst: the aggregate share, yes", "an_cells", [
  {"say": "Now the tests, as the roles themselves. The analyst reads the aggregate share: how many members fall in each paid band, per month, and what they were paid. No identifiers at all.", "show": ["l1"]},
 ], label=SQLLAB, width=110),
term(SA, "Analyst: gold, no", "an_gold", [
  {"say": "The analyst tries gold, with real member I Ds: refused, because it has no USE SCHEMA on gold.", "show": ["l1"]},
 ], label=SQLLAB, width=110),
term(SA, "Auditor: sees what exists, reads no data", "au_tables", [
  {"say": "The auditor lists the tables in silver: allowed, thanks to BROWSE. It can see that claims, quarantine and members exist, with their comments and tags.", "show": ["l1"]},
 ], label=SQLLAB, width=110),
term(SA, "…but can't read them", "au_data", [
  {"say": "But reading the claims is refused. Oversight without exposure.", "show": ["l1"]},
 ], label=SQLLAB, width=110),
term(SA, "Engineer: prod is read-only", "eng_delete_prod", [
  {"say": "And the engineer tries to delete a claim in production: refused, no MODIFY. In prod, only the pipeline writes. A mistake at three in the morning can't delete production data.", "show": ["l1"]},
 ], label=SQLLAB, width=110),
]
