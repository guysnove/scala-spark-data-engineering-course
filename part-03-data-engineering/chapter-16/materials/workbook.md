# Chapter 16 Workbook — Data Quality, Validation and Data Contracts

- **Video:** `Chapter_16_Data_Quality_Validation_and_Data_Contracts.mp4`
- **Code:** `code/data-quality` (package `dq`). The solutions are in `code/solutions`, which runs inside `../data-quality`.
- **Setup:**
  1. Run `sbt "runMain dq.MakeClaims"`. It writes the reference data and three daily batches to `data/`.
  2. Run `sbt "runMain dq.QualityPipeline 2026-11-01"`, then `2026-11-02` and `2026-11-03`.
  3. Run `sbt "runMain dq.QualityPipeline report"`.
- **Versions:** Spark 4.2.1, Delta Lake 4.4.1 and spark-hive; Scala 2.13.18; Java 21; ScalaTest 3.2.
- **Data:** synthetic healthcare claims, with no real patients, providers or diagnosis codes. Codes look like `DX-RES-01`.

## Learning objectives
- Data quality as fitness for purpose, and its dimensions: completeness, validity, accuracy, consistency, uniqueness, integrity and timeliness.
- Profiling before writing rules. Watch out: `min` and `max` on text compare as text.
- Schema validation; business rules (row level, error or warn); referential integrity.
- Duplicates of three kinds:
  - exact copies;
  - the same key with different content;
  - the same claim under different keys (probable duplicates).
- Invalid records: quarantine with the raw text and every failed rule; repair only with agreed rules; release after review.
- Data contracts: schema, rules, checks, owner, consumers and SLA, all versioned. Compatible versus breaking changes.
- Reconciliation, metrics, thresholds (warn and fail), quality gates, alert severities, and tests for the framework.

## Tables the pipeline writes
| Table | Purpose |
|---|---|
| `silver.claims` | valid rows from published (or released) batches, with `_dq_warnings` |
| `dq.quarantine` | invalid rows: `raw` (JSON text, as sent), `errors` (array of rule names), `key`, `batch` |
| `dq.rule_metrics` | per batch and rule: dimension, severity, failed, failed_pct |
| `dq.check_results` | per batch and check: metric value and PASS / WARN / FAIL |
| `dq.batches` | per batch: status (PUBLISHED, HELD, REJECTED or RELEASED) and the reconciliation counts |
| `dq.held` | valid rows from batches the gate held back |
| `dq.alerts` | alert history; the message payloads go to `data/alerts/*.json` (no external service) |

## Real results from the course machine
| Measurement | Result |
|---|---|
| Batch 1 | 20,032 = 19,735 valid + 265 invalid + 32 duplicates → **PUBLISHED** with 4 warnings |
| Batch 2 | 20,348 = 17,568 + 2,483 + 297 → **HELD**: 4 checks failed (member_id 0.9812, duplicates 0.0146, orphans 0.0191, valid rate 0.8762) |
| Batch 3 | **REJECTED**: `member_id` missing, `patient_id` unexpected; CRITICAL alert |
| Profile of batch 2 | 383 null members (1.88%); 422 `PAYED`; 404 `dx res 1`; 426 `DX-XX-99`; text min/max of the amounts is misleading |
| Duplicates in batch 2 | 297 exact copies; 0 conflicting; 51 probable duplicates (re-sent under new ids), which no rule catches |
| Contract compatibility | v1.0 → v1.1 compatible; v1.0 → v2.0 not compatible (3 reasons) |
| Repair with agreed rules | 754 of 2,483 quarantined rows pass after the corrections; 1,729 still need the producer |
| Release (run twice) | 17,568 rows inserted, then 0 (MERGE on `claim_id`) |
| CHECK constraint | the write fails as a whole: 0 rows written; writing only the rows that pass: 20,004 rows |
| Tests | 3 of 3 passed |

## Troubleshooting
| You see | Fix |
|---|---|
| `Path does not exist: data/incoming/...` | run `MakeClaims` first, from inside `data-quality` |
| `Table or view not found: dq.quarantine` | run the pipeline for at least one batch before `report`, `repair` or `Scorecard` |
| Re-running a batch doubles its metrics | the pipeline appends. Delete `spark-warehouse/` and `metastore_db/` and start again (see the extension exercise) |
| `DELTA_VIOLATE_CONSTRAINT_WITH_VALUES` | expected in `Remediation constraints`: the CHECK constraint rejected the write |

## Extension (optional)
Make `QualityPipeline.run` idempotent: before writing, delete the batch's earlier rows from every `dq.*` table and from `silver.claims`. Then a corrected batch can be re-run safely.
