# Chapter 18 — Exercises

Work in `code/claims-cdc` after `MakeSource` and the five batches (including the crash and re-run of batch 3).

Solutions are in `code/solutions` (`sbt "runMain solutions.<Name>"`) and in `solutions.md`.

## Guided 1 — Snapshot diff (done together: `cdc.SnapshotDiff`)
Classify the changes from 1 to 2 Nov using snapshots only, then compare with the change feed.

## Guided 2 — Apply CDC with MERGE (done together: `cdc.ClaimsCdc`)
Apply the changes, handling:
- duplicates;
- held transactions;
- the lsn guard;
- tombstones;
- SCD 1 and SCD 2.

## Guided 3 — Crash, recover, correct history (done together)
Crash batch 3 with `--crash`, then re-run it. In batch 4, follow claim CL0000095 as its history is re-split.

## Guided 4 — Point in time from history
For each day, reconstruct the live claims at 23:59:59 from `silver.claims_history`, then compare them with that day's snapshot.

## Independent A — Does order matter?
Read the 3 and 4 Nov files in that order. Compare "last row delivered wins" with "highest lsn wins". How many claims differ, and why?

## Independent B — What history enables
Calculate:
- the average number of days from SUBMITTED to a decision (PAID or DENIED), by final status;
- the number of versions per claim.

## Independent C — Reprocess an old batch
Delete 2 Nov's rows from `ops.applied_events` and process 2 Nov again. Show that the current table, the history table and the live total amount are unchanged.
