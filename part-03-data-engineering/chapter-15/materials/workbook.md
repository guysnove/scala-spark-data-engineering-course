# Chapter 15 Workbook — Advanced Data Ingestion and Integration

- **Video:** `Chapter_15_Advanced_Data_Ingestion_and_Integration.mp4`
- **Code:** `code/ingestion` (package `ingest`).
- **Setup:**
  1. Run `bash scripts/make-local-secrets.sh`, then `source local.env`.
  2. Run `sbt "runMain ingest.MakeSources"`.
  3. Start the local API: `sbt "runMain ingest.MockApi"`, or `java -cp … ingest.MockApi`, in a second terminal.
- **Versions:** Spark 4.2.1 + Delta Lake 4.4.1 + spark-hive, H2 2.3.232 (JDBC), Scala 2.13.18, Java 21 (`java.net.http`, `com.sun.net.httpserver`).
- **Data:** a synthetic shop: "Customer N", example.com addresses. The REST API is a local stand-in, not a real vendor.

## Learning objectives
- Ingestion architecture: landing → framework → bronze + operational tables; batch vs streaming; pull vs push.
- Files:
  - CSV and JSON;
  - gzip and bzip2 (read natively; gzip uses one task);
  - zip (unpacked via `binaryFile`);
  - file arrival with Structured Streaming (`AvailableNow` plus a checkpoint).
- REST APIs:
  - bearer tokens from the environment;
  - pagination;
  - 429 Retry-After;
  - 5xx exponential backoff;
  - no retry on 4xx;
  - resumable landing.
- Databases: JDBC full and incremental (high watermark); pitfalls; parallel reads.
- CDC: query-based vs log-based; Delta Change Data Feed applied with MERGE.
- Schema drift, corrupt records and quarantine; source metadata; audit; reconciliation; failure recovery.

## Operational tables
| Table | Purpose |
|---|---|
| `bronze.<source>` | raw rows plus `_source`, `_run_id`, `_ingested_at` (and `_source_file` for files) |
| `ops.ingestion_audit` | one row per source per run: status, rows read/written/rejected, watermark from/to, notes |
| `ops.watermarks` | the last committed watermark per incremental source |
| `ops.files_ingested` | the file manifest: which files each run loaded |
| `ops.quarantine` | rejected rows: reason, raw text, source file |

## Real results from the course machine
| Measurement | Result |
|---|---|
| Plain CSV / .gz / .bz2 at 64 KB splits | 3 / 1 / 1 partitions (the .bz2 file is smaller than one split) |
| A .zip read as CSV | 411 rows of binary garbage, column name starting "PK"; unpacked: 2 entries (2,501 + 1,501 lines) |
| File arrival | batch 0: 4,000 rows; batch 1: 4,002; batch 2: 0 (checkpoint) |
| API demo | 401 not retried; 429s waited 1 s; 503 retried; crash after 5 pages, resume: 8 more (13 pages, 1,234 products) |
| Run 1 (API crash) | orders 20,002 read, 20,000 written, 2 quarantined; drift logged; products FAILED; customers 2,000; payments 20,000 |
| Run 2 (recover) | partial output cleaned; API resumed after page 3; 1,234 products, reconciled with the API's total |
| Source changes | customers +50 updated, +30 inserted, −10 deleted; payments 500 refunded, +4,000; 49 products changed |
| Run 3 (incremental) | products 49, customers 80, payments 4,500 |
| Run 4 | zero everywhere (idempotent) |
| Reconciliation | customers: source 2,020 vs bronze keys 2,030 → the 10 deletes the watermark missed |
| Delta Change Data Feed | watermark query: 3 rows; feed: 2 updates (pre- and post-image), 1 insert, 1 delete; the copy matches the source |

## Troubleshooting
| You see | Fix |
|---|---|
| `DB_PASSWORD is not set` | run `bash scripts/make-local-secrets.sh`, then `source local.env` |
| `Connection refused` on port 8089 | start `ingest.MockApi` first |
| HTTP 401 | wrong or missing token; check `API_TOKEN` in the environment (don't print it) |
| Garbage columns from a .zip | Spark can't read zip archives: unpack them (see `Compressed.scala`) |
| A huge .gz file is slow | one task per gzip file: ask for smaller files, or recompress |
| Rows missing after an incremental run | a late commit at the same timestamp (see exercise B), or deletes (exercise A) |
| A failed run left rows behind | `Framework.recover` removes them by run id before the next run |
