# Chapter 20 Workbook — Building Reusable Enterprise Data Engineering Frameworks (Major Project 2)

- **Video:** `Chapter_20_Building_Reusable_Enterprise_Data_Engineering_Frameworks.mp4`
- **Code:**
  - `code/framework`: the framework (Scala package `fw`, 474 lines of main code), its specs, ADRs and tests.
  - `code/solutions`: exercise solutions. This is a separate sbt project that depends on the framework.
- **Versions:** Spark 4.2.1 (Scala API), Delta Lake 4.4.1, Scala 2.13.18, Java 21, sbt 1.13.1, H2 (the demo source database).
- **Data:** all synthetic. "Customer 17" is not a person.

## Setup
1. `cd code/framework`.
2. `scripts/make-local-secrets.sh && source local.env`. This writes random demo credentials to `local.env`, which is git-ignored. Never commit it.
3. `sbt "runMain fw.demo.MakeSources"` creates the source database (POLICIES, 2,000 rows) and day 1's landing files.

## The idea in one line
Configuration says **what** (sources, mappings, rules, targets). Code says **how** (reading, writing, merging, auditing), written once and tested.

## Walkthrough (follow the video)
| Step | Command | What to look for |
|---|---|---|
| Validate | `sbt "runMain fw.Main conf/env/dev.json conf/pipelines/insurance.json validate"` | "configuration valid" |
| Validate a broken spec | `… conf/pipelines/broken.json validate` | 10 problems listed; nothing run; exit code 2 |
| Day 1 | `… insurance.json run` | policies 2,000; payments 3,000 read, 12 quarantined; claim_events 816 read, 16 duplicates dropped |
| Day 2 | `sbt "runMain fw.demo.NextDay 2026-11-02"`, then `run` | only changed policies (150) and the new files are read |
| Day 3, wrong password | `DB_PASSWORD=wrong-password sbt "… run"` | policies FAILED; payments and policy_balance SKIPPED; claim_events SUCCEEDED |
| Recover | `run` again with the right password | policies picks up from the old watermark; claim_events reports NO NEW DATA |
| Reprocess | `… reprocess payments --from 2026-11-02` | 2 files forgotten and re-read; merge inserts 0, updates 0 |
| Status | `… status` | one row per run, one column per dataset |
| Logs | `ls logs; head -n 4 logs/<run>.jsonl` | one JSON object per event |
| Another environment | `sbt "runMain fw.Main conf/env/test.json conf/pipelines/insurance.json run claim_events"` | the same spec writes to `test_*` databases |
| Catalog | `… catalog` | `docs/catalog.md`, generated from the spec |
| Tests | `sbt test` | 5 tests pass |

## The lifecycle of every dataset
read (new data only) → map (schema, types) → transform (modules) → validate (rules; failures quarantined) → write (idempotent) → reconcile (counts must add up) → commit progress (last) → audit (`ops.fw_runs`, logs).

## Questions to answer as you go
1. Which file, `dev.json` or `insurance.json`, would you change to point at a production database? Why?
2. In the day-3 run, why was `claim_events` allowed to succeed?
3. What would happen if the watermark were committed before the write, and the write then failed?
4. Read ADR 0002. What does the `_row_hash` column cost, and what does it buy?
5. Find the unit test that caught the dedupe bug. What did `expr("at DESC")` actually mean?
