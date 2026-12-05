from common import *

SU = "Unity Catalog and environments"

SCENES = [
{"type": "flow", "section": SU, "title": "From an identity to a table name", "grid": [5, 1], "box_w": 270, "box_h": 160,
 "nodes": [{"id": "i", "label": "managed identity", "sub": "access connector", "pos": [0, 0], "color": "gray"},
           {"id": "c", "label": "storage credential", "sub": "adls_course", "pos": [1, 0], "color": "orange"},
           {"id": "l", "label": "external locations", "sub": "landing · lake", "pos": [2, 0], "color": "purple"},
           {"id": "k", "label": "catalogs", "sub": "claims_dev · claims_prod", "pos": [3, 0], "color": "blue"},
           {"id": "t", "label": "tables", "sub": "claims_prod.silver.claims", "pos": [4, 0], "color": "green"}],
 "edges": [["i", "c", ""], ["c", "l", ""], ["l", "k", ""], ["k", "t", ""]],
 "steps": [
  {"say": "Unity Catalog is Databricks' governance layer: one place that says which identity may read which data, for every workspace and every kind of compute. It starts from our managed identity. A storage credential wraps it, and external locations say which storage paths it may be used for: our landing and lake containers.", "show": ["i", "c", "l", "e1", "e2"]},
  {"say": "Then catalogs: one per environment, claims dev and claims prod, each storing its managed tables in our lake. So a table has a three part name, catalog, schema, table, and nobody needs to know a storage path, or hold a key, to use it. Permissions are granted on those names.", "show": ["k", "t", "e3", "e4"]},
 ]},
vs(SU, "Step 2 script: Unity Catalog objects", {"s1": "c_infra_20"}, [
  {"say": "The second script uses the Databricks command line. The storage credential, pointing at the access connector.", "show": ["s1", "b1"]},
  {"say": "Two external locations, one per container.", "show": ["b2"]},
  {"say": "And for each environment, a catalog whose storage root is a folder in our lake, four schemas, bronze, silver, gold and ops, and a volume for artifacts: files governed like tables. Our JAR will live there.", "show": ["b3"]},
 ], {"b1": ("uc_cred", "credential → managed identity"), "b2": ("uc_loc", "where it may be used"), "b3": ("uc_cat", "one catalog per environment")}),
term(SU, "Step 2, run: validated end to end", "uc", [
  {"say": "Running it. The credential, linked to the access connector. The two locations. Then a validation, done by Databricks itself through the managed identity: read, list, write, delete, path exists, hierarchical namespace: all pass. One extra check the service runs, for an optional feature called file events, needs more roles than we granted, so the script leaves it out of the report on purpose.", "show": ["l1"]},
  {"say": "And the two catalogs, each with the same schemas, each storing its data under its own folder of the lake."},
 ], width=110),
{"type": "table", "section": SU, "title": "Environment separation: what differs, what doesn't", "cols": ["", "dev", "prod"], "widths": [3.4, 4.0, 4.0],
 "rows": [["catalog (data)", "claims_dev", "claims_prod"],
          ["storage folder", "lake/claims_dev", "lake/claims_prod"],
          ["JAR", "/Volumes/claims_dev/ops/artifacts/…-1.0.4.jar", "/Volumes/claims_prod/ops/artifacts/…-1.0.4.jar"],
          ["job", "claims-pipeline-dev (+ publish to Azure SQL)", "claims-pipeline-prod"],
          ["code", "the same JAR, the same build", "the same JAR, the same build"],
          ["in a real company, also", "its own workspace, often its own subscription", "restricted: only the deploy identity writes"]],
 "steps": [
  {"say": "Environment separation. What differs between dev and prod is configuration: the catalog, so the data; its storage folder; a copy of the JAR in each environment's volume; and the job.", "show": ["r1", "r2", "r3", "r4"]},
  {"say": "What doesn't differ is the code: the same JAR, built once. That's the point: what you tested is what runs in production. In a real company you'd go further, with separate workspaces and often separate subscriptions, and only the deployment identity allowed to write to prod. Chapter Twenty Seven covers those permissions.", "show": ["r5", "r6"]},
 ]},
]
