# Chapter 30: verification record (6 December 2026)

## Performed (real)
- **Local:**
  - 64 tests (Chapters 25–29, plus 10 new for the capstone);
  - 3 solution tests;
  - performance experiments on 1.5 million rows (local Spark 4.1.0, `local[4]`), run three times while the method was corrected; the last run is in `recorded/perf/`.
- **Environments prepared** with `infra/70-capstone.sh` (dev, QA, prod) as the platform identity.
  - QA: six tables owned by the CI identity (drift from Chapter 28) were transferred to the platform owner.
- **Dev reset** to its 3-day state before the capstone (silver `RESTORE` to version 55; bronze and quarantine days after 3 Nov deleted).
- **Enrollment system:** `dbo.member_plans` in Azure SQL (Chapter 26's free database), seeded with 20,000 plans; then 399 members moved plan, effective 2026-11-07.
- **CI:**
  - 2.0.0 (c4de5cb) and 2.0.1 (855382f) were built, tested and deployed to dev and QA (7 checks each);
  - the release v2.0.1 was created and approved by the learner, and deployed to production (7 checks passed).
- **Scenario runs in dev:** run A (day 6, two repairs), run B (the re-send), run C (day 7: rejected, then repaired), run D (full reprocessing). Each was verified with queries; everything is in `recorded/scenarios/`.
- **Costs** from Azure Cost Management, for the whole subscription. The learner granted Cost Management Reader.
- **Case study facts** (Change Healthcare) from TechCrunch, HIPAA Journal and the AHA; see `resources.md`.
- **Dev reset again after the scenarios:**
  - silver restored to version 69;
  - history restored to version 6;
  - days 6–7 deleted from bronze and quarantine;
  - so the next CI deployment's known-answer checks hold.

## Not performed / labelled
- **REST API and Kafka sources:** optional in the brief. Taught in Chapters 15 and 23, not part of this platform.
- **Performance experiments:** local, not on Databricks. Databricks runs show stage metrics; the before/after pairs were measured locally.
- **Capacity at 10×:** an estimate from measured numbers, not a load test.
- **Production daily runs:** the jobs exist in production, but no daily data was loaded there. Production ran only its deployment check.
- **Separate workspaces per environment:** one workspace for the course, as in Chapter 28.

## Real problems found (all shown in the video)
1. `AZURE_QUOTA_EXCEEDED`: 4 regional vCPUs, so one cluster at a time. A scenario run overlapped QA's CI deployment.
2. The Hadoop FileSystem API gets no Unity Catalog credentials on Databricks. Fixed in 2.0.1 with Spark's `binaryFile` reader.
3. QA table ownership drift (Chapter 28's first CI run). Ownership transferred.
4. The governance tests rejected the member-plan tables declared "internal" (they contain member ids). Fixed: restricted.
5. An impossible day (`2026-13-01`) raised a parse error instead of the clear message. Fixed in `cloud.Day`, with a test.
6. The first enrollment-change seeding didn't run: the 2.0.1 JAR wasn't packaged locally. The timeline was corrected, and the change was applied before run C's repair.
7. The first join experiment mixed two changes (join strategy and 200 partitions). It was re-run with one change at a time.

## Costs
Whole subscription, 1 Nov – 6 Dec 2026, as billed when checked (6 Dec evening, partly delayed): **$14.88**.
- Azure Databricks: $13.42, mostly the SQL warehouse.
- Virtual machines: $0.88.
- Storage: $0.42.
- Network: $0.15.

## State left behind
- dev, QA and prod all run 2.0.1. Dev is back to its 3-day state; QA and prod hold days 1–3.
- Landing holds the scenario files (days 6–7, the re-send, the portal file).
- Azure SQL `dbo.member_plans` is in its "changed" state; the database auto-pauses (free offer).
- Clusters terminate after each run; the warehouse stops after 1 idle minute.

## After the chapter
- At the learner's request (they couldn't see the catalogs), the learner's own account was granted **BROWSE** (metadata only, no data) on `claims_dev`, `claims_qa` and `claims_prod` (`recorded/setup/8_learner_browse.txt`). This grant was made outside the governance policy, so `ops/drift.sh` will report it until the policy declares it.
- Then, at the learner's request, **read access on `claims_dev` only**: USE CATALOG, USE SCHEMA, SELECT, READ VOLUME (`recorded/setup/9_learner_read_dev.txt`). No write access anywhere; QA and prod stay BROWSE only; the learner remains a workspace admin.
