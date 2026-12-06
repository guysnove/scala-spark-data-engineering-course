from common import *

SC = "Least privilege for CI/CD"

SCENES = [
{"type": "table", "section": SC, "title": "What a deploy pipeline may do", "cols": ["", "claims-cicd-nonprod", "claims-cicd-prod"], "widths": [3.0, 4.6, 4.6],
 "rows": [["deploys and runs", "dev, QA", "prod"],
          ["data", "its catalogs' pipeline schemas", "claims_prod pipeline schemas"],
          ["owns tables?", "no: changes data only", "no: changes data only"],
          ["clusters", "only through claims-job-policy", "only through claims-job-policy"],
          ["workspace", "own folder; SQL; no admin", "own folder; SQL; no admin"],
          ["secret kept in", "GitHub environment 'nonprod'", "GitHub environment 'prod' (approval)"]],
 "steps": [
  {"say": "A deployment pipeline holds the keys to production, so it's one of the most dangerous things in the platform. So we give it least privilege, like any person. Two identities: one for dev and QA, one for prod. Each deploys and runs only its environments.", "show": ["r1"]},
  {"say": "Each may change the pipeline's data, through the governance policy's new pipeline role, but owns no tables. That's why the pipeline now replaces gold's rows rather than replacing the table: replacing a table needs ownership. Clusters only through one policy. Its own folder, SQL access, nothing administrative. And the production secret lives only in GitHub's prod environment, behind an approval.", "show": ["r2", "r3", "r4", "r5", "r6"]},
 ]},
vs(SC, "One script, two ways to sign in", {"s1": "c_env"}, [
  {"say": "How the same scripts run in both places. On the course workstation they sign in as the deploy identity, from a git ignored file. In CI there's no such file: the Databricks CLI finds the client I D and secret that GitHub puts in the environment, and signs in with OAuth, machine to machine. No secret is ever written in the repository.", "show": ["s1", "b1", "b2"]},
 ], {"b1": ("en_ci", "workstation or CI"), "b2": ("en_local", "workstation only")}),
term(SC, "Who could create the CI secrets? Not the admin", "ev_secret", [
  {"say": "A real event. To store the CI secrets in GitHub, a person had to generate them in Databricks. The learner, a workspace admin, was refused. The service principals had been created by our deploy identity, which Databricks made their only manager; being an admin isn't enough to generate another identity's secrets.", "show": ["l1"]},
  {"say": "The fix: the deploy identity added the learner as a manager of both. Then the secret could be generated: scope all A P Is, valid thirty days, copied once into GitHub, and never seen by anyone else. Short lived secrets mean rotation is a habit, not an emergency."},
 ], label=EVLAB, width=124),
term(SC, "The first rehearsal: no permission to create clusters", "rehearse1", [
  {"say": "Before involving GitHub, we rehearsed a deployment exactly as CI would: as the non production identity, with no workstation credentials. Validate, plan and deploy worked. The run failed straight away: you are not authorized to create clusters.", "show": ["l1"]},
 ], label=RECLAB, width=124),
vs(SC, "The answer: a cluster policy, not a broader permission", {"s1": "c_policy"}, [
  {"say": "We could have given the identity permission to create any cluster. Instead: a cluster policy. The comment says it. The identities may create exactly one kind of cluster.", "show": ["s1", "b1"]},
  {"say": "A job cluster, on runtime eighteen, one D4ds v5 node, single user, tagged with a cost center, and at most two D B Us per hour. Everything fixed; nothing for a pipeline, or an attacker with its secret, to inflate.", "show": ["b2"]},
  {"say": "And only the two CI identities may use it.", "show": ["b3"]},
 ], {"b1": ("cp_why", "why"), "b2": ("cp_def", "fixed shape, ≤ 2 DBU/h"), "b3": ("cp_acl", "who may use it")}),
term(SC, "The policy, as it is now", "policy", [
  {"say": "The policy as Databricks holds it, applied again today: who may use it, and every rule.", "show": ["l1"]},
 ], width=124),
term(SC, "The rehearsal, again: green", "rehearse2", [
  {"say": "And the rehearsal again, with the policy: deployed, the job ran on a policy cluster, and all seven deployment checks passed. Now GitHub could take over.", "show": ["l1"]},
 ], label=RECLAB, width=124),
]
