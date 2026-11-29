# Chapter 24 — Exercises

Start the broker and run the system at least once (see the workbook). Solutions: `code/solutions` (`sbt "runMain solutions.<Name>"`, run in `../monitoring`).

## Guided 1 — State and joins (done together)
Read `Monitor.valid`, `Rules.apply` and the `transactions`/`blocked` queries. For each stateful operator, name what bounds its state.

## Guided 2 — Exactly-once (done together)
Read `alertSink` and `Notifier`. Explain why a replayed batch creates no duplicate alerts or notifications.

## Guided 3 — Failure (done together)
Run `Monitor crash-rules 3` after producing more events; inspect the rules checkpoint; recover; verify. Then `Monitor fail-rules 6` and watch the supervisor.

## Guided 4 — Operate (done together)
Run `StateBench hdfs|rocksdb`, `Throughput 1000|20000` and `Health`; read `logs/metrics.jsonl`.

## Independent A — The watermark trade-off
Count valid, de-duplicated transactions per 5-minute window with a 1-minute and a 10-minute watermark. Report rows dropped as too late, transactions in closed windows, and peak state.

## Independent B — Why idempotent?
Take ten alerts as one batch and write them twice to a new Delta table: once with append, once with MERGE on `alert_id`. Count rows and distinct alerts after each write.

## Independent C — State that never shrinks
De-duplicate the whole topic by `txn_id` with `dropDuplicates` and with `dropDuplicatesWithinWatermark`, and print the state rows after each micro-batch.
