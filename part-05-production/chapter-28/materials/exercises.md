# Chapter 28 Exercises

Job runs cost money: about $0.09 per deployment run. GitHub Actions minutes are free for public repositories.

## Guided (done with the video)
1. **Build an artifact.** Run `sbt test` (39 tests), then `sbt package`; then `jar tf target/claims-platform-1.2.0.jar`. Count the classes, and check there's no `org/apache/spark`.
2. **The job as a bundle.** Read the `targets` in `databricks.yml`. Run `databricks bundle validate -t prod`, then `ops/as.sh claims-pipeline@prod bundle plan -t prod --var version=1.2.0`. Read *what* would change, not just the count.
3. **An environment as code.** In `infra/tofu`, run `tofu init -backend-config=key=claims-qa.tfstate`, then `tofu plan -var env=qa`. The answer should be: no changes.
4. **Ship it.** Push a change under `claims-platform/`. Watch build → dev → QA. Publish a release `vX.Y.Z` that matches `build.sbt`, approve it, and read the deployment log in `claims_prod/ops/logs/deployments/`. To roll back, run the workflow manually from the previous tag.

## Independent
- **A · One more check.** Add a deployment check that the run used the Spark version `build.sbt` compiles against: compare `ops.run_log.spark_version` with `sparkVersion`.
- **B · Grow the environment.** Add a `share` schema to the `schemas` map in `main.tf` and read the plan. Don't apply it.
- **C · Release notes.** List every change to the platform's code and workflow since the last release tag, using Git alone.
