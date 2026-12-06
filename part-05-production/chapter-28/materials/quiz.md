# Chapter 28 Quiz (answers at the end)
1. Continuous delivery here means… (a) prod on every commit (b) every passing commit is deployed to dev and QA, so main is always releasable (c) nightly builds (d) careful manual deploys
2. Why build the JAR once and deploy the same file everywhere? (a) speed (b) what you tested must be exactly what you release (c) GitHub requires it (d) bundles can't build
3. What does `tofu plan` do? (a) creates resources (b) shows what would change, changing nothing (c) deletes state (d) formats code
4. The CI identity couldn't create clusters. What did we do? (a) workspace admin (b) allow-cluster-create (c) a cluster policy: one fixed cluster shape, ≤ 2 DBU/h (d) all-purpose cluster
5. Where is the production Databricks secret? (a) databricks.yml (b) the repository (c) GitHub's prod environment, behind an approval (d) local.env
6. The first CI deploy showed failure although the run succeeded. Why? (a) tests failed (b) a failing log copy in the EXIT trap became the exit code under `set -e` (c) the policy (d) GitHub outage
7. Why was release v1.2.0 first rejected for prod? (a) tests (b) the environment's v* rule was a branch rule, not a tag rule (c) no approval (d) wrong version
8. How were dev and QA rolled back to 1.2.0? (a) edited by hand (b) git revert + push; CI rebuilt and redeployed with every check (c) deleted catalogs (d) a backup

**Answers:** 1 b · 2 b · 3 b · 4 c · 5 c · 6 b · 7 b · 8 b
