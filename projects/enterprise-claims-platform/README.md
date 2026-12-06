# Project 4: Enterprise Healthcare Claims Platform

The course's final project, built progressively from Chapter 25 to Chapter 30. The code is in
[`part-06-capstone/chapter-30/code/claims-platform`](../../part-06-capstone/chapter-30/code/claims-platform) (version 2.0.1).
**All data is synthetic**: no real members, claims or providers.

## 1. Requirements

| Area | Requirement | Where |
|---|---|---|
| Sources | CSV, gzip-compressed CSV, JSON lines, a relational extract (Azure SQL over JDBC) | `platform.Sources`, `platform.Enrollment` |
| Ingestion | configurable readers; file and schema validation; file tracking (SHA-256); duplicate files; audit log | `platform.FileTracker`, `platform.Ingest`, `ops.file_log` |
| Bronze | raw rows as text, with source system, file, fingerprint, load day | `bronze.claims_raw` |
| Silver | cleansing, type and rule validation, dedup, latest version (merge), full history, quarantine | `cloud.Transform`, `cloud.CloudPipeline` |
| History | every claim version; member plans as SCD type 2 | `silver.claims_history`, `silver.member_plans` |
| Gold | per member and month; per plan and month (point in time); operations per day | `gold.member_month`, `gold.paid_by_plan_month`, `gold.ops_daily` |
| Engineering | Scala modules, ScalaTest (64 tests), CI/CD, Databricks bundle, monitoring, reprocessing | `src/test`, `.github/workflows/claims-platform.yml`, `databricks.yml`, `obs.*`, `platform.Reprocess` |
| Governance | classification, masks, least privilege, governance as code | `gov.*` (Chapter 27) |
| Optional | REST API and Kafka sources | taught in Chapters 15 and 23; **not used** by this platform |

## 2. Architecture

```mermaid
flowchart LR
  CH[clearinghouse<br/>CSV, CSV.gz] --> IN
  PO[provider portal<br/>JSON lines] --> IN
  IN[ingest<br/>fingerprint, validate, decide] --> BR[(bronze.claims_raw)]
  IN --> FL[(ops.file_log)]
  SQL[(Azure SQL<br/>dbo.member_plans)] -->|JDBC| EN[enrollment] --> MP[(silver.member_plans<br/>SCD2)]
  BR --> SV[silver: validate, merge, history] --> SC[(silver.claims)] & SH[(silver.claims_history)] & SQ[(silver.claims_quarantine)]
  SC --> GD[gold] --> G1[(member_month)] & G2[(paid_by_plan_month)] & G3[(ops_daily)]
  MP --> GD
  GD --> MO[monitor: 7 checks] --> H[(ops.health / ops.alerts)]
```

One Databricks job per environment, `claims-daily-<env>`, runs `enrollment` and `ingest`, then `silver`, `gold`, and
`monitor` (which runs even if a task failed). `claims-reprocess-<env>` rebuilds silver and gold from bronze.
`claims-platform-<env>` is the deployment check (3 known days, 7 checks).

Environments: `claims_dev`, `claims_qa` and `claims_prod`, in one Azure Databricks workspace (in a company: one workspace each).

## 3. Build and test

```bash
cd part-06-capstone/chapter-30/code/claims-platform
sbt test       # 64 tests, local Spark 4.1.0, no cloud needed
sbt package    # target/claims-platform-2.0.1.jar (thin: Spark is provided by Databricks)
```
JDK 21, sbt 1.13.1, Scala 2.13.16. Databricks Runtime 18 LTS (Spark 4.1.0).

## 4. Sample data (synthetic)

```bash
sbt "runMain cloud.MakeData --days=7 --only=2026-11-06,2026-11-07 --gzip=2026-11-06,2026-11-07 --out=data/landing/claims"
sbt "runMain cloud.MakePortal --day=2026-11-06 --out=data/landing/portal"   # includes the 3 marked claims
ops/seed_enrollment.sh initial|changed                                     # the enrollment system's table in Azure SQL
```
Each file is about 300,000 rows. About 1% of rows break a rule, and a quarter of later days are updates.

## 5. Schemas

| Table | Columns |
|---|---|
| raw contract (CSV header, JSON fields) | claim_id, version, member_id, service_date, amount, status, updated_at (all text) |
| silver.claims | claim_id, version INT, member_id, service_date DATE, amount DECIMAL(12,2), status, updated_at TIMESTAMP, source_file |
| silver.member_plans | member_id, plan, valid_from, valid_to (9999-12-31 while current), is_current |
| ops.file_log | file_name, path, source, system, day, size_bytes, file_sha256, status, reason, rows, run_id, logged_at |

The full DDL is in `infra/sql/60-observability.sql` and `infra/sql/70-capstone.sql`; the contracts are in `cloud.Schemas`.

## 6. Deployment

1. **Infrastructure, once per environment, as the platform identity:**
   - `infra/70-capstone.sh <env>`: tables, columns, and the secret ACL;
   - Chapters 26–28 scripts for storage, catalogs, roles and the cluster policy.
2. **Push to `main`:** GitHub Actions builds and tests, then deploys to dev and QA, each with 7 deployment checks.
3. **Release:** publish a GitHub release `vX.Y.Z` that matches `build.sbt`. A reviewer approves the `prod` environment; then production deploys and checks.
4. **Roll back:** revert and push, or run the workflow from the previous tag.

## 7. Demonstration

Chapter 30's video, `Chapter_30_Enterprise_Healthcare_Claims_Processing_and_Analytics_Platform.mp4`, shows all ten tests,
run for real on 6 December 2026. The records are in `part-06-capstone/chapter-30/recorded/`.

## 8. Troubleshooting

| Symptom | Cause | Fix |
|---|---|---|
| Cluster terminated: `AZURE_QUOTA_EXCEEDED_EXCEPTION` | the subscription's 4 regional vCPUs are in use (one cluster at a time) | wait and repair the run, or request more quota |
| `SparkKeyProviderException … fs.azure.account.key` | code used the Hadoop FileSystem API; Unity Catalog gives credentials only to Spark's readers | use `spark.read` (e.g. `binaryFile`), never `Path.getFileSystem` |
| A file is `REJECTED: unreadable: EOFException` | the transfer was cut off | ask the sender to re-send, then repair the run with `job_parameters` |
| A file is `DUPLICATE` | the same bytes were already loaded under another name | nothing to do; the file was skipped |
| `--day must be a date` | a run without a day (the parameter has no default, on purpose) | pass `day` when you run or repair |
| `freshness CRITICAL` | no successful load for the day | see `runbooks/stale-data.md` |
| A corrected file doesn't fix silver | the merge keeps rows of the same version | restore, then reload (`runbooks/data-quality-alert.md`) |
| `PERMISSION_DENIED … does not have SELECT` in setup | a table isn't owned by the platform identity (drift) | transfer ownership as the current owner |

## 9. Final documentation

- Chapter 30 materials:
  - [workbook](../../part-06-capstone/chapter-30/materials/workbook.md);
  - [verification record](../../part-06-capstone/chapter-30/materials/verification/README.md).
- Operations:
  - [runbooks](../../part-06-capstone/chapter-30/code/claims-platform/runbooks/);
  - [production readiness review](../../part-06-capstone/chapter-30/code/claims-platform/docs/production-readiness-review.md) (from Chapter 29).
- Earlier stages:
  - Chapters 25 (tests);
  - Chapter 26 (Azure);
  - Chapter 27 (governance);
  - Chapter 28 (CI/CD);
  - Chapter 29 (observability).
