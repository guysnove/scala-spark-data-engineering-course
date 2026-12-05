# Chapter 27 Exercises: Data Governance, Security, and Enterprise Data Management

All data is synthetic. Everything except the job runs uses the SQL warehouse, which bills while it runs and auto-stops after 5 minutes. Job runs are marked PAID.

## Guided exercises (done with the video)

### Guided 1 · Classify and own
1. Open `src/main/scala/gov/Policy.scala`. For each table, find its level, owner, steward and retention.
2. Run `sbt "testOnly gov.PolicySpec"`. Then delete the phone mask in the policy and run it again: which message appears? Put the mask back.
3. Run `sbt "runMain gov.Render claims_prod prod ops/roles.txt"` and find the statements for `silver.members`.

### Guided 2 · Least privilege, proven
1. Run `bash infra/35-roles.sh` (idempotent) and read which entitlement each role gets.
2. Run `bash infra/40-governance.sh prod`. How many statements are applied, and does the drift check report anything?
3. As each role, try reading gold, the share tables, silver and ops (`ops/sql_as.sh <role> "…"`). Fill in a table of allowed and refused.
4. As the engineer, try `DELETE` in prod and an `INSERT` with a negative amount in dev. What stops each one?

### Guided 3 · Protect and share
1. Read the same three members as the owner (`ops/sql.sh`) and as the engineer. Which values change, and how?
2. Count members as both. Why is the difference 199?
3. Read `share.paid_by_month` as the analyst. Are any cells suppressed? Why not?
4. Grant the analyst `SELECT` on the whole `share` schema by hand, then run `ops/drift.sh prod`, then `--fix`.

### Guided 4 · Evidence
1. `python3 ops/lineage.py claims_prod.gold.member_month` and `… gold.member_month paid`.
2. `python3 ops/audit.py --who claims-analyst --denied` (events arrive in about 5–15 minutes).
3. `bash infra/45-key-vault.sh`; then `ops/as.sh claims-analyst secrets get-secret claims-kv pseudo-key`.
4. `bash infra/47-retention.sh`: read the lifecycle rule, the quarantine dry run and the Delta retention properties.
5. *(PAID, about $0.10)* Run the governance job, and read the scanner's log lines.

## Independent exercises

### A · An access review
Write one SQL query over `claims_prod.information_schema` that lists every grant held by a role (not the owner), with the classification tag of the table or schema. Flag `REVIEW` when a restricted table is readable by anyone but the engineer.

### B · A new detector
Teach `Detect` to recognise Medicare Beneficiary Identifiers, using CMS's published format: 11 characters, position types C A AN N A AN N A A N N, never the letters S, L, O, I, B, Z, and optional dashes. Write the tests first: CMS's example `1EG4-TE5-MK73` with and without dashes, a forbidden letter, a member id, and the column-name fallback.

### C · Retention from tags
In SQL, read every table's `retention` tag from `information_schema.table_tags` and compute its cutoff date: today minus the retention in years. A scheduled job would delete older rows.
