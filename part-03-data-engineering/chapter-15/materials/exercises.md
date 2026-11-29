# Chapter 15 — Exercises

Work in `code/ingestion`, after:
1. `source local.env`;
2. `MakeSources`;
3. starting `MockApi`;
4. the `IngestAll` sequence: `run crash-api`, `run`, `SourceChanges`, `run`.

Solutions are in `code/solutions`, which runs inside `../ingestion` (`sbt "runMain solutions.<Name>"`), and in `solutions.md`.

## Guided 1 — A resilient API client (done together: `ingest.ApiDemo`)
Exercise each behaviour:
- a wrong token gives 401, which is not retried;
- 429 waits for Retry-After;
- 503 backs off;
- after a crash, the client resumes from the state file.

## Guided 2 — Incremental loads (done together: `ingest.IngestAll`)
1. Run a full load, then an incremental load after the source changes, then a run with nothing new.
2. Read the audit table and the reconciliation.

## Guided 3 — File arrival (done together: `ingest.FileArrival`)
1. Deliver files one at a time with an atomic rename.
2. Process them with `readStream`, a checkpoint and `Trigger.AvailableNow`.

## Guided 4 — Add a source
Implement `IngestSource` for gzip-compressed JSON returns. Run it twice, then check:
- the audit rows;
- the quarantined line;
- that the second run read nothing.

## Independent A — Detect deletes
Read only the keys of `customers` from the source. Anti-join bronze against them to find deleted customers, then record them in `ops.deleted_keys` with a MERGE, so a re-run adds nothing new.

## Independent B — The watermark edge
1. Commit a customer whose `updated_at` equals the current watermark.
2. Show that `>` misses it.
3. Show that `>=` plus an anti-join on (key, updated_at) catches it, without duplicating what bronze already has.

## Independent C — Parallel JDBC
Read `payments` with 1 connection, then with 4 (`partitionColumn = payment_id`, bounds 1…24,000). Time both twice, and check the rows per partition. Does parallelism help on this small local database?
