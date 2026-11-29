# Chapter 17 — Exercises

Work in `code/pipeline` after `MakeRaw`, with the run sequence from the video:
1. `run 2026-11-01`, then the same command again, then with `--force`;
2. the backfill `run 2026-11-02:2026-11-05`, with and without `FAIL_STEP`;
3. `run 2026-11-06:2026-11-07`;
4. re-deliver 4 Nov, then `run 2026-11-04 --force`.

Solutions are in `code/solutions` (`sbt "runMain solutions.<Name>"`) and in `solutions.md`.

## Guided 1 — The mapping-driven silver step (done together)
Read `conf/mappings/silver_dispensing.csv`. Find where `SilverDispensing` applies it, de-duplicates, hashes and merges.

## Guided 2 — Run, re-run, backfill, resume (done together)
Show that re-running is safe. Inject a failure in a backfill and resume with the same command.

## Guided 3 — Late data and reprocessing (done together)
Find the gold dates the 6 Nov batch recomputed. Re-deliver 4 Nov and reprocess it.

## Guided 4 — A gold table from configuration
Add a `gold_payer_mix` step using `etl.steps.GoldSql`, with SQL over `changed_dispensing`: transactions, revenue and revenue share per day and payer. Run 1 and 2 Nov. Explain why 1 Nov produced no rows.

## Independent A — A missing file
Run 8 November. Which steps fail, which are blocked, and which still run? What exit status does the run report?

## Independent B — Late arrivals
Using silver's audit columns and `ops.step_runs`, list the rows that arrived in a later batch than their event date, and the gold dates each batch recomputed.

## Independent C — Reconcile the layers
For each batch, check that bronze rows minus duplicates equals distinct transactions equals silver rows from that batch. Then check that gold revenue equals silver revenue on every date.
