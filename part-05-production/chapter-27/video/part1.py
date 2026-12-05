from common import *

SW = "Welcome"; SG = "Governance fundamentals"

SCENES = [
{"type": "title", "section": SW, "title": "Chapter 27", "text": "Data Governance, Security, and Enterprise Data Management",
 "sub": "Governance controls for the synthetic claims platform, designed as code, tested, and applied for real in Unity Catalog and Azure: ownership, classification, role-based access, masking, de-identification, lineage, auditing, encryption, secrets and retention.",
 "steps": [
  {"say": "Welcome to Chapter Twenty Seven: data governance, security, and enterprise data management. In Chapter Twenty Six our claims pipeline went to Azure Databricks. It works; but right now, only one identity can read anything, and nobody has written down what the data is, who owns it, or who should see it. In this chapter we fix that. We design governance controls for the claims platform as Scala code, test them, and apply them for real in Unity Catalog and Azure. And then we prove they work, by logging in as different roles and trying. As always, every row of data is synthetic: no real members, no real patients."},
 ]},
{"type": "bullets", "section": SW, "title": "By the end of this chapter, you can…", "numbered": True,
 "items": ["Explain governance: ownership, stewardship, classification, policy", "Classify sensitive data: PII, PHI, direct and quasi-identifiers",
           "Write governance as tested code and apply it to Unity Catalog", "Grant least-privilege, role-based access, and prove it by testing",
           "Mask columns, filter rows, and publish de-identified data", "Find sensitive data, track lineage, and read audit logs",
           "Manage secrets and encryption; set retention and quality rules", "Explain HIPAA basics and governance at enterprise scale"],
 "steps": [
  {"say": "The plan. What governance is: ownership, stewardship, classification and policy. And how to recognise sensitive data: personal and health information, direct and indirect identifiers.", "show": ["i1", "i2"]},
  {"say": "Then governance as code: a policy written in Scala, unit tested, and compiled to Unity Catalog statements. With least privilege role based access, tested by actually trying as each role.", "show": ["i3", "i4"]},
  {"say": "Column masks, row filters, and a de identified data product for analysts. A scanner that finds sensitive data nobody tagged, lineage, and audit logs.", "show": ["i5", "i6"]},
  {"say": "Secrets in Azure Key Vault, encryption, retention and data quality rules. And finally the compliance basics, mainly HIPAA, and what changes at enterprise scale.", "show": ["i7", "i8"]},
 ]},
{"type": "cards", "section": SG, "title": "What data governance is", "cols": 2,
 "cards": [{"head": "Decisions", "body": "What is this data, how sensitive is it, who may use it and for what, how long do we keep it.", "color": "blue"},
           {"head": "People", "body": "Owners decide, stewards look after meaning and quality, custodians run the platform.", "color": "green"},
           {"head": "Controls", "body": "The decisions turned into things that actually happen: grants, masks, tags, constraints, retention rules.", "color": "orange"},
           {"head": "Evidence", "body": "Proof the controls work and are used: tests, audit logs, lineage, scan results.", "color": "purple"}],
 "steps": [
  {"say": "Data governance is often described as a committee and a stack of documents. It's better thought of as four things. Decisions: what is this data, how sensitive is it, who may use it and for what purpose, and how long do we keep it. And people who make those decisions: owners, stewards and custodians.", "show": ["c1", "c2"]},
  {"say": "Then controls: the decisions turned into things that actually happen, like grants, masks, tags, constraints, and retention rules. And evidence: proof that the controls exist and work, such as tests, audit logs, lineage and scan results. A policy with no control is a wish. A control with no evidence is a hope. This chapter builds all four.", "show": ["c3", "c4"]},
 ]},
{"type": "table", "section": SG, "title": "Ownership: who does what", "cols": ["Role", "Responsible for", "In our platform"], "widths": [2.4, 5.2, 4.6],
 "rows": [["Data owner", "Accountable: approves access, sets classification and retention", "claims-data-owner (the platform team)"],
          ["Data steward", "Meaning, definitions, quality rules, answering questions", "claims operations, member services, finance analytics…"],
          ["Custodian", "Runs the platform: storage, compute, backups, the controls", "the deploy identity and its scripts"],
          ["Consumer", "Uses the data within the purpose they were granted", "engineer, analyst, auditor roles"]],
 "steps": [
  {"say": "Ownership. Every table needs an owner, the person or team accountable for it: they approve access, set the classification, and decide retention. A steward looks after meaning and quality: what does paid mean, and who to ask when the numbers look wrong.", "show": ["r1", "r2"]},
  {"say": "A custodian runs the platform and its controls; and consumers use the data, within the purpose they were granted. In our platform the owner is the platform team, whose identity also runs the pipeline. Each table names a steward. And three consumer roles: engineer, analyst and auditor. We'll write all of this down as code in a moment.", "show": ["r3", "r4"]},
 ]},
term(SG, "Where we start: default deny", "before_grants_catalog", [
  {"say": "First, where we start, recorded before any governance was applied. Unity Catalog denies by default. The production catalog has no grants at all: only its owner, our pipeline identity, can use it. No tags either.", "show": ["l1"]},
 ], label=BEFLAB, width=110),
term(SG, "…and what a role sees: nothing", "before_analyst_gold", [
  {"say": "And here is the analyst role trying to read the gold table: refused, because it doesn't even have USE CATALOG. Default deny is the right starting point: secure, but useless for everyone else. Governance is how we open it up exactly as far as each role needs, and no further.", "show": ["l1"]},
 ], label=BEFLAB, width=110),
]
