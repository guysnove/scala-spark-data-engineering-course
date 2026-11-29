# ADR 0003: Progress (files, watermarks) is committed last

**Status:** accepted · **Date:** 2026-11-29

## Context
Delta commits one table atomically, not several. A dataset run writes the target, the quarantine and the progress records.

## Decision
The file manifest (`ops.fw_files`) and the high watermark (`ops.fw_watermarks`) are written only after the target write and reconciliation succeed.

## Consequences
- If a run fails anywhere, the next run reads the same input again. Idempotent writes (ADR 0002) make that harmless.
- Recovery is "run again". Reprocessing is "remove progress records, then run again".
- The cost: a failed run's quarantine rows may be written twice. They carry `run_id`, so they can be told apart.
