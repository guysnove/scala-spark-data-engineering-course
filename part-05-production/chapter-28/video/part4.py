from common import *

SK = "Bundles: the job as code"

SCENES = [
{"type": "compare", "section": SK, "title": "Chapter 26's way, and a bundle",
 "left": {"head": "Before: scripts", "color": "orange", "items": ["a Python script wrote the job's JSON", "a shell script created or updated it", "one job per environment, edited separately", "what's deployed? ask the workspace"]},
 "right": {"head": "Now: a Databricks bundle", "color": "green", "items": ["one YAML file: databricks.yml", "validate, plan, deploy: like infrastructure as code", "targets: dev, qa, prod; only variables differ", "the bundle knows what it deployed (its state)"]},
 "steps": [
  {"say": "In Chapter Twenty Six we deployed with scripts: one wrote the job's J SON, another created or updated it. It worked, but each environment was edited separately, and nothing recorded what had been deployed.", "show": ["L"]},
  {"say": "Now the job is described in a Databricks bundle, which Databricks now calls Declarative Automation Bundles. One YAML file, databricks dot yml. You validate it, plan it to see what would change, and deploy it. One definition, three targets, where only variables differ; and the bundle keeps state, so it knows what it deployed.", "show": ["R"]},
 ]},
vs(SK, "Variables, and where things go", {"s1": "c_bundle_top"}, [
  {"say": "The top of the bundle. Variables: the catalog, the identity that runs the pipeline, the version, and the cluster policy, which is looked up by name rather than hard coded.", "show": ["s1", "b1"]},
  {"say": "And where things go: the bundle's files live in the deploying identity's own workspace folder, not in Shared, which anyone can write to. The validator warned us about exactly that. The JAR goes to the environment's volume.", "show": ["b2"]},
 ], {"b1": ("bd_vars", "variables"), "b2": ("bd_ws", "where it deploys")}),
vs(SK, "The artifact, the identity, the cluster", {"s1": "c_bundle_job"}, [
  {"say": "The artifact: the JAR that CI built, by its versioned name. Run as: the job runs as the environment's identity, not as whoever deployed it last.", "show": ["s1", "b1", "b2"]},
  {"say": "And the job cluster uses the cluster policy. We'll see why the policy exists in a moment: it was the answer to a real failure.", "show": ["b3"]},
 ], {"b1": ("bd_art", "the versioned JAR"), "b2": ("bd_runas", "runs as"), "b3": ("bd_policy", "cluster policy")}),
vs(SK, "Targets: what differs per environment", {"s1": "c_bundle_targets"}, [
  {"say": "The targets. Dev, QA and prod differ only in two variables: the catalog, and the identity. Prod is in production mode, which adds safety checks, and has one fixed folder, so there's only ever one production copy. Environment specific configuration lives here, in one reviewed file; not in someone's head.", "show": ["s1", "b1"]},
 ], {"b1": ("bd_targets", "dev · qa · prod")}),
term(SK, "Validate", "validate", [
  {"say": "Validating the production target: the configuration is checked against the workspace, variables resolved, the cluster policy found by name. One warning, and a useful one: give the deploying identity view access to its deployed files with a top level permissions block. A good first exercise.", "show": ["l1"]},
 ], width=110),
term(SK, "Plan, as the production identity", "plan_prod", [
  {"say": "And a plan, run as the production identity itself, with version one point two point zero, the version in production. One to change. Not what we expected; so we read what it would change.", "show": ["l1"]},
  {"say": "One field on each task: run as R E P L, which Databricks sets to true on its side, and our file doesn't mention. Deploying would change nothing that matters. And an earlier attempt showed a second difference: this workstation had version one point twenty eight of the Databricks CLI, while CI pins one point thirty; the plan warned about it, and we upgraded to match. Two lessons. Read what a plan changes, not just the count. And pin your deployment tools to one version, everywhere."},
 ], width=110),
term(SK, "What each environment runs", "versions", [
  {"say": "What each environment runs right now: all three jobs on version one point two point zero, each running as its own identity, each reading the JAR from its own catalog's volume.", "show": ["l1"]},
 ], width=124),
]
