# Chapter 18 Workbook — Incremental Processing, CDC, Delta Lake, and Historical Data

- **Video:** `Chapter_18_Incremental_Processing_CDC_Delta_Lake_and_Historical_Data.mp4`
- **Code:** `code/claims-cdc` (package `cdc`). The solutions are in `code/solutions` and run inside `../claims-cdc`.
- **Setup:** run `sbt "runMain cdc.MakeSource"`, then `sbt "runMain cdc.ClaimsCdc process 2026-11-01"` and so on through `2026-11-05`.
- **Versions:** Spark 4.2.1, Delta Lake 4.4.1 and spark-hive; Scala 2.13.18; Java 21; ScalaTest 3.2.
- **Data:** a synthetic claims system. No real people, providers or claims.

## Learning objectives
- Full versus incremental loads. CDC patterns: snapshot diff, high watermark (cannot see deletes), triggers, log-based CDC, table change feeds.
- The five problems of change feeds, and the rule for each:
  - duplicates (keep one per lsn);
  - ordering (order by lsn);
  - transactions (apply only complete ones);
  - late records;
  - schema changes.
- Upsert strategies. A guarded MERGE (`s.lsn > t.lsn`) is order-safe and idempotent. Tombstones (`is_deleted`) stop a late change from resurrecting a deleted claim.
- SCD 1 (`claims_current`) and SCD 2 (`claims_history`) from the same changes. Late changes are skipped in current and re-split into history.
- Schema evolution: `mergeSchema` for bronze and `schema.autoMerge.enabled` for MERGE. Renames and type changes are not allowed.
- Delta maintenance (`DESCRIBE DETAIL`, `OPTIMIZE … ZORDER BY`, `VACUUM`, time travel, `RESTORE`).
- Recovery: write silver first and progress last, then re-run the batch.
- Testing: reconcile with the source's snapshot, compare against a full recompute, and unit-test the hard cases.

## Tables
| Table | Purpose |
|---|---|
| `bronze.cdc_events` | every event as delivered, plus `_file_day` and `_ingested_at` |
| `silver.claims_current` | SCD 1: the latest state per claim, with tombstones |
| `silver.claims_history` | SCD 2: one row per change (`valid_from`, `valid_to`, `is_current`, `is_deleted`) |
| `ops.applied_events` | the progress record: which lsns are applied, and in which batch |
| `ops.cdc_batches` | one row per batch: events, duplicates, applied, held, late, and MERGE counts |

## Real results from the course machine
| Measurement | Result |
|---|---|
| Snapshot diff, 1 → 2 Nov | 2,000 inserts, 6,000 updates, 103 deletes, 13,897 unchanged; the 2 Nov feed has 7,903 events (200 late) |
| Batch 1 | 20,000 applied; reconciles: MATCH |
| Batch 2 | 7,636 applied, **267 held** (incomplete transactions); reconciles: DIFFERENT (461 / 351, explained by late events) |
| Batch 3, crashed | silver written, progress not written; exit code 1 |
| Batch 3, re-run | current: 8,109 skipped (equal lsn); history: 0 changes; progress recorded |
| Batch 4 | schema evolution (`denial_reason`); **467 late**; 105 skipped in current; history re-split; reconciles: MATCH |
| Batch 5 | reconciles: MATCH |
| Full recompute vs incremental | current 28,000 / 28,000, 0 differences; history 51,222 / 51,222, 0 differences |
| Point in time from history (Guided 4) | all 5 days equal the source's snapshots, including 2 and 3 Nov |
| Delivery order vs lsn (Independent A) | 1,615 of 14,303 claims would get the wrong status |
| Tests | 4 of 4 passed |

## Troubleshooting
| You see | Fix |
|---|---|
| `Path does not exist: data/cdc/…` | run `MakeSource` first, from inside `claims-cdc` |
| `held back N (incomplete transactions)` | expected; they apply when the rest of the transaction arrives |
| reconciliation `DIFFERENT` | expected while late events are outstanding; it should be MATCH once everything has arrived |
| time travel fails after `Maintenance` | VACUUM (with 0 hours retention, demo only) removed the old files |
