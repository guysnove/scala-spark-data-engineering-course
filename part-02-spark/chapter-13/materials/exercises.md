# Chapter 13 — Exercises

Work in `code/spark-lakehouse`. First run:
- `sbt "runMain lake.MakeShop"`;
- the pipeline: `init`, then `run 2026-11-01`, `run 2026-11-02` and `run 2026-11-03`.

Solutions are in `code/solutions` (run `sbt "runMain solutions.<Name>"`) and in `solutions.md`.

## Guided 1 — SQL, step by step (done together: `lake.SqlSubqueries`, `lake.SqlWindows`)
1. Put customers into tiers by delivered spend, using CTEs and `CASE`.
2. Find the top 3 countries per year with `rank()` and `QUALIFY`.
3. Build a calendar with `WITH RECURSIVE` and `LEFT JOIN` the orders to it.

## Guided 2 — Change a Delta table (done together: `lake.DeltaDml`)
1. Run an `UPDATE` and a `DELETE`.
2. `MERGE` day 1's changes, keeping only the latest change per order.
3. Read each commit's `operationMetrics`.
4. Switch on deletion vectors and delete again. Compare `numCopiedRows`.

## Guided 3 — Undo a mistake (done together: `lake.DeltaHistory`)
1. Read `DESCRIBE HISTORY`.
2. Read the table with `VERSION AS OF` and `TIMESTAMP AS OF`.
3. Diff two versions with `EXCEPT`.
4. `RESTORE` the table. What did the restore also undo?

## Guided 4 — DataFrame → SQL
Rewrite "the top 2 products by 2026 delivered revenue in each category" in SQL, using a CTE, `dense_rank()` and `QUALIFY`. Then check:
- Do the SQL and DataFrame versions return the same rows?
- Do their physical plans use the same operators?

## Independent A — What changed?
Using time travel on `silver.orders`, compare the version written by the first daily load with the current table. Count:
- the status transitions (was → now);
- the orders added since that load.

## Independent B — Erasure, for real
On a copy of the customers table:
1. `DELETE` customer C01234.
2. Show that `VERSION AS OF 0` still returns them.
3. `VACUUM` the table (with the retention check disabled, as a demo only) and show that the old version can no longer be read.

## Independent C — A guarded MERGE
1. Add `CHECK (amount > 0)` to a copy of the October orders.
2. `MERGE` a batch of 1,000 new orders in which 3 have a negative amount. What happens?
3. Write the bad rows to a quarantine table with a reason, and merge the rest.
