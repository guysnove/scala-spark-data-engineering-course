# Chapter 30 Workbook: Build an Enterprise Healthcare Claims Processing and Analytics Platform

- **Video:** `Chapter_30_Enterprise_Healthcare_Claims_Processing_and_Analytics_Platform.mp4`
- **Code:** `code/claims-platform`, version **2.0.1**. Project documentation: [`projects/enterprise-claims-platform`](../../../projects/enterprise-claims-platform/README.md).
- **New in 2.0:**
  - `platform.Sources`: sources as configuration;
  - `platform.FileTracker`: listing, SHA-256, validation and decisions, through Spark's `binaryFile` reader;
  - `platform.Ingest`: landing to bronze, plus `ops.file_log`;
  - `platform.Enrollment`: Azure SQL to member-plan SCD2. `platform.SeedEnrollment` plays the enrollment system;
  - `platform.Gold`: `paid_by_plan_month` (point in time) and `ops_daily`;
  - `platform.Reprocess`: the full rebuild, with before/after proof;
  - `platform.Perf`: the performance experiments;
  - `cloud.MakePortal` (JSON source), `MakeData --gzip`, and `cloud.Day` (a day must be a real date);
  - silver now keeps `claims_history`;
  - `infra/70-capstone.sh` and `infra/sql/70-capstone.sql`;
  - the jobs `claims-daily-<env>` (5 tasks, no default day) and `claims-reprocess-<env>`.
- **Recorded:** `recorded/`, with the setup, the CI runs, every scenario run (Jobs API records and verification queries), the performance experiments, and costs.
- **Data:** synthetic only.

## The ten tests: what happened (6 December 2026, dev unless stated)
| # | Test | Evidence |
|---|---|---|
| 1 | new file | `claims_2026-11-06.csv.gz` (300,000 rows) and `portal_2026-11-06.jsonl` (2,003) LOADED; bronze labelled by system and file |
| 2 | invalid record | C90000001 (−150.00) in quarantine: `["bad amount"]`; the rest of the file loaded |
| 3 | duplicate file | `claims_2026-11-06_resend.csv.gz`: DUPLICATE, 0 rows ("same bytes as claims_2026-11-06.csv.gz"); silver unchanged (991,624 claims) |
| 4 | updated transaction | C00000123: silver holds version 9 ($777.77); `claims_history` holds versions 1 ($1,140.86) and 9 |
| 5 | late-arriving record | C90000002, service date 2026-08-15, sent 2026-11-06: in silver, and counted in August |
| 6 | failed job | (a) **unplanned:** `AZURE_QUOTA_EXCEEDED`, 4 regional vCPUs, used by QA's deployment; (b) **unplanned:** the Hadoop FileSystem API had no Unity Catalog credentials (bug, fixed in 2.0.1); (c) **planned:** day 7's cut-off gzip was REJECTED and the run failed |
| 7 | retry | `enrollment`'s automatic retry succeeded after the quota freed; runs A and C were repaired with `job_parameters` |
| 8 | full reprocessing | `claims-reprocess-dev`: 5 days replayed in 154 s; every total identical (silver 1,234,410 claims, $1,543,956,296.66) |
| 9 | slow Spark operation | local, 1.5M rows: Scala UDFs 2.1 s vs built-in 1.3 s; 200 vs 8 shuffle partitions 9.7 s vs 2.1 s; sort-merge vs broadcast 2.5 s vs 1.9 s; no cache vs cache 5.7 s vs 0.9 s; skew: no split, no gain |
| 10 | deployment to a separate environment | release v2.0.1 to production through CI, approved by the learner (see verification) |

## Findings worth remembering
- Validation reads the whole file, so a truncated gzip is caught before a single row lands.
- The same file *name* again is a re-run (loaded again); the same *bytes* under another name are a duplicate (skipped).
- On Unity Catalog clusters, only Spark's readers get storage credentials. Local tests can't catch this.
- QA's tables created by CI in Chapter 28 were owned by the CI identity (drift). Ownership was transferred.
- The governance tests rejected the new member-plan tables declared as "internal": they contain member ids.
- The subscription allows one 4-core cluster at a time: CI and scenario runs must not overlap.

## Summary
- Sources are configuration. Readers, tracking and validation are generic.
- Every file is fingerprinted, validated and logged, then loaded, marked duplicate, or rejected.
- Bronze keeps everything; silver keeps the truth; history never overwrites.
- Gold prices each claim by the plan valid on its service date.
- Capacity needs a retry; a bug needs a fix and a new version; data needs a repair.
- Reprocessing proves itself: before equals after.
- Measure, then tune. Ship through CI/CD with approval.
