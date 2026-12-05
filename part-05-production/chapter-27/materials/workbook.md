# Chapter 27 Workbook: Data Governance, Security, and Enterprise Data Management

- **Video:** `Chapter_27_Data_Governance_Security_and_Enterprise_Data_Management.mp4`
- **Code:** `code/claims-governance`. This is the Chapter 26 project (package `cloud`) plus package `gov`:
  - `Policy.scala`: the governance policy as code, with `Rules`.
  - `Sql.scala`: compiles the policy to Unity Catalog SQL, with `Render` and `Desired`.
  - `Detect.scala`: sensitive-data detectors and HMAC pseudonyms.
  - `GovJobs.scala`: the Spark jobs `MakeMembers`, `Deidentify` and `Scanner`.
  - Tests in `src/test/scala/gov`.
- **Solutions:** `code/solutions`.
- **Recorded:** `recorded/`, containing:
  - the "before" state;
  - the governance job's run and repair (Jobs API record with task output);
  - the review sequence;
  - the remote-filtering evidence from the driver log.
- **Versions:** the same as Chapter 26: Databricks Runtime 18 LTS (Spark 4.1.0, Scala 2.13.16, JDK 21), sbt 1.13.1, ScalaTest 3.2.19. Scala API only.
- **Data:** synthetic only.
  - 20,000 synthetic members: names from short fixed lists, phones in the fictional 555-01xx range, emails at example.com.
  - About 1% are flagged `restricted`.
  - No real people. Not legal advice.

## The governance controls
| Control | Where | Applied by |
|---|---|---|
| Classification, owner, steward, retention (table tags); PII/PHI (column tags); comments | `Policy.scala` | `infra/40-governance.sh` |
| Column masks (names, birth date → year, ZIP → 3 digits, phone → last 4, email → domain); row filter (restricted members) | `Sql.maskFunctions`, `Policy.scala` | `infra/40-governance.sh` |
| CHECK constraints `amount_not_negative`, `status_known` on `silver.claims` | `Policy.scala` | `infra/40-governance.sh` |
| Grants per role and environment (default deny everywhere else) | `ClaimsPolicy.access` | `infra/40-governance.sh`; drift checked by `ops/drift.sh` |
| Role identities `claims-engineer`, `claims-analyst`, `claims-auditor` (stand-ins for Entra groups) | `infra/35-roles.sh` | Databricks SQL access entitlement and CAN_USE on the warehouse only |
| Pseudonymised member-level share (HMAC-SHA256, key in Key Vault); aggregate share with cells under 11 suppressed | `gov.Deidentify` | job `claims-governance-prod` |
| Sensitive-data scanner (fails on untagged sensitive columns) | `gov.Scanner`, `gov.Detect` | job `claims-governance-prod` |
| Key Vault `kv-scala-course-1a4668` and Key Vault-backed scope `claims-kv` | `infra/45-key-vault.sh` | |
| Audit logs (9 categories) to storage account `staudit1a4668`, kept 365 days, read-only for the platform team | `infra/46-audit-logs.sh`, `ops/audit.py` | |
| Retention: landing files Cool after 30 days, deleted after 7 years; Delta history 30/7 days; quarantine 90 days (dry run) | `infra/47-retention.sh` | |
| Lineage (automatic) | `ops/lineage.py` (Lineage Tracking API) | |

## Access per role (production)
| Role | May read | May not |
|---|---|---|
| claims-engineer | silver (members masked, restricted rows hidden), gold, ops | write anything in prod; read secrets |
| claims-analyst | `share.paid_by_month` only | gold, silver, the pseudonymised member-level share, secrets |
| claims-auditor | ops (run log, scan results), and BROWSE (names, comments, tags) everywhere | any claim or member data |
| claims-data-owner (pipeline) | everything, unmasked; owner of all objects | n/a |

## The main commands
```
cd code/claims-governance
. ops/env.sh
sbt "testOnly gov.*"                          # the policy rules, compiler, detectors, pseudonyms
bash infra/35-roles.sh                        # role identities (idempotent)
bash infra/40-governance.sh prod              # apply the policy, then check drift
bash ops/drift.sh prod --fix                  # revoke grants the policy no longer wants
bash ops/sql_as.sh claims-analyst "SELECT …"  # run SQL as a role (1-hour OAuth secret, never printed)
bash ops/as.sh claims-analyst secrets list-scopes
python3 ops/lineage.py claims_prod.gold.member_month [column]
python3 ops/audit.py --who claims-analyst --denied
bash infra/45-key-vault.sh; bash infra/46-audit-logs.sh; bash infra/47-retention.sh
bash infra/30-deploy.sh governance && bash ops/runjob.sh <job id> governance   # PAID: ~$0.10 a run
```

## Real findings in this chapter
1. **Masks and CHECK constraints can't be combined.** Unity Catalog refused column masks on a table with CHECK constraints (`COLUMN_MASKS_FEATURE_NOT_SUPPORTED.CHECK_CONSTRAINT`). The members rules moved into `MakeMembers`, and a policy rule now forbids the combination.
2. **The first scan failed with 11 untagged sensitive columns.** The repair run, after the policy was applied, passed.
3. **Masked tables read from a job cluster go through remote data filtering.** The driver log shows a `remoteFilteringId` for each masked read.
4. **A review of our own design** found that the member-level "deid" share is pseudonymised, not de-identified. It was reclassified as confidential; the rules test then failed; the analyst was narrowed to the aggregate; and drift detection found and revoked the old schema-wide grant.
5. **Account-level groups and system tables need an account admin.** Our deploy identity deliberately isn't one, so roles are service principals, and audit and lineage use Azure diagnostic logs and the Lineage API.
6. **`az keyvault create` needs Microsoft Graph**, which this network blocks, so the vault was created through the ARM REST API.
