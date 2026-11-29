# ADR 0007: Quarantine bad rows; reconcile every write

**Status:** accepted · **Date:** 2026-11-29

## Context
Bad rows are normal. Losing rows silently is not.

## Decision
- **Rules:** rules are SQL conditions in the specification. A row that fails an `error` rule goes to `quarantine.<dataset>` with the rule names. A failed `warn` rule is only recorded on the row (`_warnings`).
- **Reconciliation control:** after every write, two conditions must hold:
  - every input row is accounted for: `read = valid + quarantined + dropped by transforms`;
  - the target changed by exactly what was written (`after − before = inserted`, or `= valid` for overwrite).

  If either fails, the dataset fails and its progress is not committed.

## Consequences
- Every number in `ops.fw_runs` adds up, and a mismatch stops the dataset instead of publishing.
- A transform that legitimately removes rows (dedupe, filter) is counted as "dropped", not hidden.
