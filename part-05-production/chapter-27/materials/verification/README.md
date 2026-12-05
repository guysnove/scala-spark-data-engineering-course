# Chapter 27: verification record (5 December 2026)

## Environment
- Same Azure subscription, workspace and Unity Catalog metastore as Chapter 26.
- New in this chapter:
  - role service principals `claims-engineer`, `claims-analyst` and `claims-auditor` (workspace-created; Databricks SQL access only);
  - Key Vault `kv-scala-course-1a4668` and the Key Vault-backed scope `claims-kv`;
  - audit storage account `staudit1a4668` with diagnostic setting `audit-to-storage`;
  - lifecycle rules;
  - job `claims-governance-prod` (397966834581880).
- Local: sbt 1.13.1, Scala 2.13.16, ScalaTest 3.2.19. VS Code (code-server) 1.117 with Metals for the code screenshots.

## Performed (real; shown in the video)
- **Before any controls (recorded):** no grants on `claims_prod`; 0 tagged columns; the analyst and the engineer refused (no USE CATALOG).
- **Governance job run 925861379625278 (PAID):**
  - make_members: 20,000 rows. Setup took 562 s.
  - deidentify: 68,370 member rows, 18 cells, 0 suppressed.
  - scan: FAILED, 11 sensitive columns untagged.
- **The policy applied to prod:**
  - The first apply failed: column masks were refused on a table with CHECK constraints.
  - Fixed, then 98 statements applied.
  - After the review, 99 statements; applied again during recording with no change.
- **Repair run:** the scan was re-run alone and passed (11 sensitive columns, all tagged). Setup took 562 s, the run 101 s. The driver log shows remote data filtering for the masked reads (11 `remoteFilteringId` lines).
- **Access tested as each role:**
  - Analyst: aggregate share yes; gold no; members no; pseudonymised share no (after the review).
  - Auditor: BROWSE lists tables; reading data is refused; the scan results can be read.
  - Engineer: masked members (19,801 visible; the owner sees 20,000 with 199 restricted); prod DELETE refused; a dev INSERT with a negative amount refused by the CHECK constraint.
  - Secret read refused for the analyst and the engineer.
- **The review sequence (recorded):**
  1. Reclassify `share.member_month_deid` as confidential: 5 rule tests fail.
  2. Narrow the analyst to `share.paid_by_month`: 8 pass.
  3. The drift check finds 1 extra grant (SELECT on schema `share`).
  4. `--fix` revokes it: no drift.
- **Lineage** through the Lineage Tracking API, by table and by column (`paid` ← `silver.claims.amount`, `status`).
- **Audit:** denied events read from the diagnostic logs (getSchema 403 for the analyst on gold; table credential 403 for the engineer's prod write; getSecret refused for both).
- **Encryption checked:** storage HTTPS-only, TLS 1.2, Microsoft-managed keys; Azure SQL TDE enabled; SQL server TLS 1.2.
- **Key Vault:** a 32-byte key generated and stored without being printed; the Key Vault-backed scope created; Databricks' access policy added automatically.
- **Retention:** landing lifecycle rule (Cool after 30 days, delete after 2,555 days); quarantine dry run (0 due); Delta retention properties; VACUUM dry run (0 files).
- **Tests:** 19 governance tests and the 16 earlier ones pass. The solutions run: A, B (9 tests) and C.

## Not performed (documented only)
- Account-level groups, SCIM, and system tables (`system.access.audit`, lineage, billing). They need an account admin; the attempt to list system schemas was refused ("User is not an account admin").
- Tag-based (ABAC) policies, customer-managed keys, infrastructure encryption (it can only be set when an account is created), and private networking.
- Any legal or compliance review. HIPAA and GDPR are explained as concepts, not as legal advice.

## Findings recorded honestly
- Masks and CHECK constraints can't be combined in Unity Catalog. Now a policy rule.
- The member-level share was misnamed and misclassified as de-identified. Found by our own review, fixed in the policy, enforced by a test, and the stale grant removed by drift detection.
- `ops.environment` has no classification. Found by exercise A; left as the learner's fix.
- `az keyvault create` needs Microsoft Graph, which this network blocks, so the vault was created through the ARM REST API.
- In-place parsing bugs while building the scripts were fixed before recording:
  - `40-governance.sh` exited early under `set -e`, then treated padded table names as missing;
  - the first version of `drift.sh` misread the `USE_CATALOG` spelling of the information schema.
- Cluster start-up took 562 s for each of the two governance runs, against about 112 s on 1 December. Not investigated.
- The auditor's refused read of silver does not appear in the collected audit categories.

## Costs (estimates, from list prices)
- Job clusters: about 23 minutes in total. 23/60 × ($0.226 VM + 1 DBU × $0.30) ≈ $0.20.
- Remote data filtering for the masked reads is billed as serverless compute; the amount is unknown.
- SQL warehouse (2X-Small, $2.80/h while running): this chapter's many short queries kept it on for an estimated 2–3 hours, about $6–8.
- Key Vault and the audit storage account: cents.
- The Cost Management API is still not readable (HTTP 429), so these are not billed amounts.

## Nothing left running
After recording, clusters are terminated and the warehouse auto-stops after 5 minutes.
