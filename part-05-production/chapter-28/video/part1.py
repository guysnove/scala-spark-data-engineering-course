from common import *

SW = "Welcome"; SD = "From development to deployment"

SCENES = [
{"type": "title", "section": SW, "title": "Chapter 28", "text": "CI/CD, Infrastructure as Code, and Production Deployment",
 "sub": "The claims platform, built, tested and deployed by GitHub Actions to dev, QA and production on Azure Databricks: a bundle, an environment created as code, least-privilege deploy identities, deployment checks, an approved release, and a rollback.",
 "steps": [
  {"say": "Welcome to Chapter Twenty Eight: continuous integration and delivery, infrastructure as code, and production deployment. Until now, our pipeline reached Databricks because someone ran a script from a laptop. In this chapter, nobody deploys by hand. A change is pushed to GitHub; GitHub Actions builds it, runs every test, and deploys it to dev, then QA, checking the result each time. Production needs a release, and a person's approval. Everything you'll see ran for real on the sixth of December, including what went wrong. And as always, the data is synthetic."},
 ]},
{"type": "bullets", "section": SW, "title": "By the end of this chapter, you can…", "numbered": True,
 "items": ["Explain CI/CD, environments, and why deployments must be repeatable", "Use a Git workflow with versions, tags and releases",
           "Build, test, version and publish a Scala JAR as an artifact", "Describe Databricks jobs and environments as a bundle",
           "Create infrastructure as code with Terraform / OpenTofu", "Give CI least-privilege identities, secrets and compute",
           "Write a GitHub Actions workflow with an approval gate", "Validate deployments, and roll back"],
 "steps": [
  {"say": "The plan. What CI and CD are, why environments exist, and why every deployment must be repeatable. A Git workflow with versions, tags and releases.", "show": ["i1", "i2"]},
  {"say": "Building, testing, versioning and publishing our Scala JAR. Describing the Databricks job and its environments as a bundle. And creating a whole new environment as code, with Terraform's open source twin.", "show": ["i3", "i4", "i5"]},
  {"say": "Then the security of the pipeline itself: identities, secrets and compute for CI, all least privilege. The GitHub Actions workflow, with an approval gate in front of production. And finally, how to check a deployment, and how to roll one back.", "show": ["i6", "i7", "i8"]},
 ]},
{"type": "flow", "section": SD, "title": "From a commit to production", "grid": [6, 1], "box_w": 230, "box_h": 150,
 "nodes": [{"id": "c", "label": "commit", "sub": "push to main", "pos": [0, 0], "color": "gray"},
           {"id": "b", "label": "build + test", "sub": "sbt test, package", "pos": [1, 0], "color": "blue"},
           {"id": "d", "label": "dev", "sub": "deploy, run, check", "pos": [2, 0], "color": "green"},
           {"id": "q", "label": "QA", "sub": "deploy, run, check", "pos": [3, 0], "color": "green"},
           {"id": "r", "label": "release", "sub": "tag vX.Y.Z + approval", "pos": [4, 0], "color": "orange"},
           {"id": "p", "label": "prod", "sub": "deploy, run, check", "pos": [5, 0], "color": "purple"}],
 "edges": [["c", "b", ""], ["b", "d", ""], ["d", "q", ""], ["q", "r", ""], ["r", "p", ""]],
 "steps": [
  {"say": "The whole journey, on one line. Continuous integration: every commit is built and tested automatically, so problems show up within minutes of being made.", "show": ["c", "b", "e1"]},
  {"say": "Continuous delivery: every commit that passes is deployed to dev, run, and checked; then to QA, the same way. So at any moment, main is something we could release.", "show": ["d", "q", "e2", "e3"]},
  {"say": "And production: only a release does that. A version tag, and a person who approves. Every step is a program, not a person's memory. That's what makes deployments repeatable: the same steps, in the same order, every time, with a record.", "show": ["r", "p", "e4", "e5"]},
 ]},
{"type": "table", "section": SD, "title": "Three environments", "cols": ["", "dev", "QA", "prod"], "widths": [2.6, 3.2, 3.2, 3.2],
 "rows": [["purpose", "try changes; break things", "test a release candidate", "the real thing"],
          ["catalog (data)", "claims_dev", "claims_qa (new, as code)", "claims_prod"],
          ["deployed by / runs as", "claims-cicd-nonprod", "claims-cicd-nonprod", "claims-cicd-prod"],
          ["deployed when", "every push to main", "after dev passes", "a release tag, after approval"],
          ["people may", "read and write", "read", "read (masked), never write"]],
 "steps": [
  {"say": "Three environments. Dev, where changes are tried and things can break. QA, where a release candidate is tested exactly as it will run in production. And prod.", "show": ["r1"]},
  {"say": "Each has its own catalog, so its own data; QA's was created in this chapter, as code. Its own identity deploys it and runs it; dev and QA share the non production one. They're deployed at different moments: dev and QA on every push to main, prod only for a release, after approval. And people's access narrows towards production: read and write in dev, read only in QA and prod.", "show": ["r2", "r3", "r4", "r5"]},
 ]},
{"type": "compare", "section": SD, "title": "One workspace here; separate workspaces in a company",
 "left": {"head": "In this course (labelled)", "color": "orange", "items": ["all three in one Databricks workspace", "separated by catalogs, identities, jobs, folders", "keeps the free Azure credit for the course", "a mistake in dev is still near prod"]},
 "right": {"head": "In a company", "color": "blue", "items": ["one workspace per environment", "often one Azure subscription each", "a dev identity can't even see prod", "our bundle: one line per target (host)"]},
 "steps": [
  {"say": "An honest difference. In this course, all three environments live in one Databricks workspace. They're separated by catalogs, identities, jobs and folders. That keeps the free Azure credit for the course; but a mistake in dev is still one workspace away from prod.", "show": ["L"]},
  {"say": "Companies usually give each environment its own workspace, often its own Azure subscription, so a dev identity can't even see production. Our bundle is ready for that: each target can name its own workspace host, one line each.", "show": ["R"]},
 ]},
]
