from common import *

SI = "Infrastructure as code"

SCENES = [
{"type": "cards", "section": SI, "title": "Infrastructure as code", "cols": 2,
 "cards": [{"head": "Declare, don't click", "body": "Describe what should exist in files; a tool compares it with what does exist and makes the difference.", "color": "blue"},
           {"head": "Plan, then apply", "body": "See every change before it happens; apply exactly that plan.", "color": "green"},
           {"head": "State", "body": "The tool's record of what it manages, stored centrally and locked, so two people can't apply at once.", "color": "orange"},
           {"head": "Terraform / OpenTofu", "body": "The common language (HCL). OpenTofu: the open-source fork, same language. We used it here.", "color": "purple"}],
 "steps": [
  {"say": "Infrastructure as code. Instead of clicking resources into existence, you describe what should exist in files. A tool compares that with what does exist, and makes the difference. Before anything changes, it shows a plan; you apply exactly that plan.", "show": ["c1", "c2"]},
  {"say": "The tool keeps state: its record of what it manages, stored centrally and locked, so two people can't apply at the same time. Terraform is the most common tool. We used OpenTofu, its open source fork, with the same language. Why: Terraform's download site is blocked on this course's network, while OpenTofu is published on GitHub. Our setup scripts from Chapters Twenty Six and Twenty Seven are idempotent, but they're not this: they don't plan, and they don't keep state.", "show": ["c3", "c4"]},
 ]},
vs(SI, "The QA environment, declared", {"s1": "c_tofu_top"}, [
  {"say": "The QA environment, in main dot tf. Why OpenTofu, in a comment. The state backend: a blob in our storage account, reached with Entra I D, so no storage keys.", "show": ["s1", "b1", "b2"]},
  {"say": "And a variable, env, that only accepts dev, QA or prod. The same file could create any environment.", "show": ["b3"]},
 ], {"b1": ("tf_why", "why OpenTofu"), "b2": ("tf_backend", "shared state"), "b3": ("tf_var", "validated input")}),
vs(SI, "Catalog, schemas, volumes", {"s1": "c_tofu_res"}, [
  {"say": "The resources: a catalog with its own folder in the lake; four schemas, from one map with a comment each; and the two volumes, for artifacts and logs. Grants are not here: they come from the governance policy, so each concern has exactly one source.", "show": ["s1", "b1", "b2", "b3"]},
 ], {"b1": ("tf_catalog", "catalog"), "b2": ("tf_schema", "4 schemas"), "b3": ("tf_volume", "2 volumes")}),
term(SI, "Plan", "tofu1", [
  {"say": "The plan, recorded when QA was created: seven resources to add, every one listed with its settings.", "show": ["l1"]},
 ], label=RECLAB.replace("Azure Databricks · Runtime 18 LTS", "OpenTofu 1.12.0 · Databricks provider 1.146.0"), width=110),
term(SI, "Apply", "tofu2", [
  {"say": "Apply: the catalog, then the four schemas, then the volumes, in dependency order, in about two seconds.", "show": ["l1"]},
 ], label=RECLAB.replace("Azure Databricks · Runtime 18 LTS", "OpenTofu 1.12.0 · Databricks provider 1.146.0"), width=110),
term(SI, "Plan again, today: no changes", "tofu_plan", [
  {"say": "And the plan run again today: no changes; the infrastructure matches the configuration. That's the check you'd schedule to catch drift, the same idea as the grants drift check in Chapter Twenty Seven.", "show": ["l1"]},
 ], width=110),
]
