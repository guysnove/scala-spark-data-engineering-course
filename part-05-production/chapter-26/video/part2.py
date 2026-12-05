from common import *

SA = "Storage and secure access"

SCENES = [
term(SA, "The resource group: everything in one place", "rg", [
  {"say": "Let's look at what's in the subscription. One resource group, in East US Two. Inside it: the storage account, the Databricks workspace, an access connector, which we'll explain in a moment, and an Azure SQL server with its database. The SQL server is in Central US: East US and East US Two both refused new SQL servers for our new subscription, with the message 'not accepting creation of new servers at this time'. Capacity restrictions like that are common on new and free subscriptions.", "show": ["l1"]},
 ], width=100),
term(SA, "ADLS Gen2: a storage account with a hierarchical namespace", "storage", [
  {"say": "The data lake. A storage account, StorageV2, locally redundant, the cheapest option. The setting that makes it Azure Data Lake Storage Gen2 is the hierarchical namespace: true. That gives real directories, so renaming a folder is one operation rather than copying every file, and it gives the abfss protocol Spark uses. Public blob access is off, and old TLS versions are refused.", "show": ["l1"]},
 ], width=110),
term(SA, "The Databricks workspace", "workspace", [
  {"say": "The Databricks workspace: the web application, A P Is and metadata where notebooks, jobs and clusters live. Premium tier, which Unity Catalog needs, and its own address. Databricks also created a managed resource group, which holds the network and the machines of our clusters; we can't change it, but it's billed to our subscription.", "show": ["l1"]},
  {"say": "No public I P is false, the decision from the cost section. Our robot account, a service principal, signed in and is a workspace admin. And the catalogs it can see: our two; the workspace's default catalog; and two that Databricks provides: samples, with example data, and system, with tables such as billing and audit logs."},
 ], width=110),
{"type": "compare", "section": SA, "title": "Three ways to let a job read storage",
 "left": {"head": "Account key / SAS token", "color": "orange", "items": ["a secret string that grants access", "must be stored, rotated, kept out of code", "leaks = full access until rotated", "no per-identity audit"]},
 "right": {"head": "Identity + RBAC (what we use)", "color": "green", "items": ["a managed identity: Azure holds its credentials", "a service principal: an app identity, with a secret we keep in local.env", "access by role, on one scope: one storage account", "every access logged per identity"]},
 "steps": [
  {"say": "Authentication: who are you. Authorization: what may you do. There are two families of answer for storage. The old way is a key: an account key or a shared access signature, a secret string that grants access to whoever holds it. It has to be stored, rotated, kept out of code, and if it leaks, it works for anyone until someone notices.", "show": ["L"]},
  {"say": "The modern way is identities. A managed identity is an identity whose credentials Azure itself holds and rotates: there's no secret for us to leak. A service principal is an application identity: ours is the robot account that deploys everything, and its secret lives only in a git ignored file. Each identity gets a role, on the narrowest scope that works: one storage account, not the subscription. And every access is logged against the identity that made it.", "show": ["R"]},
 ]},
vs(SA, "Step 1 script: a managed identity and two role assignments", {"s1": "c_infra_10"}, [
  {"say": "The first infrastructure script. An access connector for Azure Databricks: a resource whose only job is to carry a system assigned managed identity. Unity Catalog will use it to reach our storage.", "show": ["s1", "b1"]},
  {"say": "And two role assignments: Storage Blob Data Contributor, on this one storage account, for the access connector's identity, and for our deploying service principal, which uploads files. We call Azure's REST API directly, with a fixed assignment name per principal, so the script can run again without creating duplicates.", "show": ["b2"]},
 ], {"b1": ("in_connector", "managed identity carrier"), "b2": ("in_rbac", "RBAC on one account")}),
term(SA, "Step 1, run", "storage_access", [
  {"say": "Running it. The access connector exists with a system assigned identity. Two role assignments on the storage account, for two principals, shown by object I D. And two containers: landing, for files as they arrive, and lake, for tables. Run it again and it changes nothing: that's what idempotent infrastructure scripts give you.", "show": ["l1"]},
  {"say": "One honest note: this output is from re-running the script while recording, three days after the first run. That re-run found a bug. The old version tried to create each container, and treated the answer container already exists like a permissions delay: it waited three minutes per container before giving up. It now asks whether the container exists first. Idempotent means safe to re-run, and also quick to re-run."},
 ], width=100),
{"type": "statement", "section": SA, "title": "Things that went wrong, and what they teach",
 "text": "Our first version of this script failed twice: once because the Azure CLI looks principals up in Microsoft Graph, which our environment can't reach; once because the role assignment already existed.",
 "sub": "Fix: assign by object id through the ARM REST API, with a deterministic assignment name. Lessons: know which endpoints your tools call (corporate networks block some), and make every infrastructure step safe to re-run.",
 "steps": [
  {"say": "Honest note: the first version of this script failed twice. The Azure command line looks principals up in Microsoft Graph, which our environment's network doesn't allow. And when the role already existed, the C L I's error path called Graph again.", "show": ["s"]},
  {"say": "The fix was to assign by object I D through Azure's REST A P I, with a deterministic assignment name. Two lessons that apply in every company network: know which endpoints your tools call, because firewalls block some of them, and make every infrastructure step safe to run twice.", "show": ["sub"]},
 ]},
term(SA, "The landing files in ADLS Gen2", "lake_files", [
  {"say": "And the data, uploaded by the deploy script with the service principal's role: three days of synthetic claim files, about nineteen megabytes each, three hundred thousand rows per day.", "show": ["l1"]},
 ], width=110),
]
