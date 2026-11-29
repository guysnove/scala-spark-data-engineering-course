# ADR 0002: Every write is idempotent, and targets are Delta tables

**Status:** accepted · **Date:** 2026-11-29

## Context
Runs fail, are retried, and are reprocessed. A write that adds rows twice when it runs twice corrupts data silently.

## Decision
- Targets are Delta tables (ACID commits, MERGE, history).
- There are three write modes:
  - `merge` on declared keys, which updates only rows whose content hash changed;
  - `overwrite` for recomputed outputs;
  - `append`, only for inputs that the file manifest or watermark already guarantees are new.

## Consequences
- Re-running or reprocessing gives the same tables, as shown in the chapter: a reprocess inserted 0 and updated 0 rows.
- `merge` needs keys. Validation rejects a merge without keys.
- The row hash adds one column (`_row_hash`) to merged tables.
