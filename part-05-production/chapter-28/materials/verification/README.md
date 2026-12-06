# Chapter 28: verification record (5–6 December 2026)

## Performed (real)
- **Bundle `claims-platform`:** targets dev, qa and prod. Validated, planned and deployed by the CI identities; the jobs run as them.
- **QA environment, created with OpenTofu 1.12.0** (the Databricks provider 1.146.0 installed from GitHub releases into a local mirror; state in the `tfstate` container of `stscalacourse1a4668`, through Entra ID): plan 7 to add → apply → re-plan with no changes. Re-planned on 6 December: no changes.
- **CI identities and access:**
  - `claims-cicd-nonprod` and `claims-cicd-prod` (Databricks service principals).
  - The governance policy gained the `claims-pipeline` role (per-environment principal), applied to qa, dev and prod with no drift.
  - READ FILES on the `landing` external location.
  - Cluster policy `claims-job-policy`.
- **Local rehearsal as the CI identity (5 Dec):** failed (no cluster permission), then passed with the policy.
- **GitHub Actions (public repository):**
  - 5 pushes and 1 release.
  - Runs, check-run records and deployment logs are under `recorded/`.
  - Production deployed once (v1.2.0), after the learner's approval.
- **Rollback:** a revert of 1.3.0, redeployed by CI to dev and QA. All three environments ended on 1.2.0.
- **Deployment checks** on every CI deployment (7 checks), and on the production run again on 6 December.
- **Solutions A, B and C**, run live (B was planned only, not applied).

## Not performed / labelled
- **Separate workspaces or subscriptions per environment:** one workspace, for cost; explained in the video.
- **Pull-request validation job:** defined, but no pull request was opened. Creating PRs from this workstation is possible but wasn't needed, and the learner merged nothing.
- **Terraform itself:** releases.hashicorp.com is blocked from this network, so OpenTofu was used. The language and provider are the same.
- **Rollback "from a tag" (manual workflow run):** explained only. The rollback performed was the revert.

## Real problems found (all shown in the video)
1. The CI identity couldn't create clusters. Fixed with a cluster policy, not a broader entitlement.
2. Replacing a table needs ownership, so the pipeline now replaces rows (`cloud.Replace`) and CI identities own nothing.
3. The learner, a workspace admin, couldn't generate the CI identities' secrets, because only the deploy identity managed them. Fixed by adding the learner as Service Principal Manager.
4. The first CI deploy was reported as failed although it succeeded: the exit-trap log copy under `set -e`. Fixed.
5. The first release was rejected: the prod environment's `v*` rule was a branch rule. Fixed in the GitHub settings by the learner.
6. A plan as the prod identity shows "1 to change": `run_as_repl`, which Databricks sets server-side. An earlier plan also warned about CLI version skew (local 1.28.0 vs CI 1.30.0); the local CLI was upgraded.
7. Earlier, while `databricks.yml` was malformed, every Databricks CLI call from the project folder failed, because the CLI loads the bundle there. The helpers now run CLI calls from `/tmp`.
8. Re-running `35-roles.sh` wiped the CI lines in `roles.txt`. They were restored; the 1.3.0 fix was rolled back with 1.3.0, so take care when re-running it at 1.2.0.
9. Git tag pushes and GitHub's write APIs are blocked from this workstation, so the learner created the release in GitHub's interface.

## Costs (estimates)
- 9 cluster runs, about 10 minutes each at ($0.226 + 1 DBU × $0.30)/h: about $0.80.
- GitHub Actions: $0 (public repository).
- See Chapter 29 for billed amounts.

## Nothing left running
Job clusters terminate after each run, and the warehouse auto-stops.
