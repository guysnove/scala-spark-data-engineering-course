# Chapter 21 — Exercises

Run the programs from `code/skew`, after `perf.MakeData` and `perf.Layout`; Independent C needs `data/claims_small_files`, which `perf.Layout` creates.

Solutions are in `code/solutions` and in `solutions.md`. Run them from `code/solutions`:
```
sbt "runMain solutions.<Name> [args]"
```

## Guided 1 — Partitions and scheduling (done together)
Run `perf.Partitions`. Then:
1. Explain Spark's split-size rule.
2. Read the task timeline: how many waves were there, and why?
3. Compare `repartition(4)` with `coalesce(4)`: count the stages, tasks and shuffle bytes of each.

## Guided 2 — Narrow, wide, shuffles, spill and layout (done together)
1. Run `perf.NarrowWide` and find `Exchange` in the plan.
2. Explain why groupBy + sum shuffles 0.5 MB.
3. Run `perf.Spill 0.05` and `perf.Spill 0.6`.
4. Run `perf.Layout` and read `PartitionFilters`.

## Guided 3 — Skew (done together)
Run `perf.Skew`. For each of the four runs, find the join stage's maximum and median records.

Then open the run in the Spark UI (`perf.History`) and find the same numbers in Summary Metrics.

## Guided 4 — The project (done together)
1. Run `perf.SlowPipeline` and read its stages in the Spark UI.
2. Name its six problems.
3. Run `perf.FastPipeline` and `perf.Compare`.

## Independent A — Windows on a skewed key
AQE's skew join handles joins only. Find each provider's latest claim (newest `service_date`, ties broken by `claim_id`) three ways:
- a window with `row_number`;
- a salted two-step window;
- an aggregate.

Check that all three agree. Then compute a running total of `amount` per provider, in date order.

Measure all four with `perf.Metrics`, with AQE off. Read the plans: what did Spark do for you?

## Independent B — How many shuffle partitions?
Aggregate paid per member (50,000 keys). Use `spark.sql.shuffle.partitions` = 2, 8, 64 and 400 with AQE off, then 400 with AQE on.

Report the tasks and the shuffle data per reduce task for each. Which setting would you choose, and why?

## Independent C — A compaction tool
Write `Compact <path> <partitionColumn> <targetMB>`. It must:
- rewrite a partitioned Parquet folder into files of about `targetMB`, keeping the partition directories;
- report the file count and the sizes before and after;
- prove that the row count and the total `amount` are unchanged.

Run it on `data/claims_small_files` with a 1 MB target.
