# Chapter 8 — Solutions

All outputs were run on the course machine (2 CPU cores, Java 21, Spark 4.2.1, Scala 2.13.18) on 28 November 2026. Timings vary between machines and runs. Code: `code/solutions`. Log: `verification/solutions_run.log`.

## Guided 1 — `PartitionCounts.scala`
```
 4 partitions ->  4 files, average 2,170 KB each
16 partitions -> 16 files, average 542 KB each
```
There is always one file per partition. Thousands of tiny files are the "small files problem".

## Guided 2 — the Spark UI (see the video)
- 4 jobs.
- Stage 0 read 257.7 MiB in 3 tasks, all `PROCESS_LOCAL`.
- Its shuffle write was only 1,525 B (18 rows). Spark sums within each partition before the shuffle (a partial `HashAggregate`), so only the partial totals cross the network.

## Guided 3 — `MoreSlices.scala` (local[3])
```
partition 0: 1, 2 on task 0.0 in stage 0.0 (TID 0)
…
partition 5: 11, 12 on task 5.0 in stage 0.0 (TID 5)
```
There are 6 tasks, and at most 3 run at the same time on `local[3]`; on `local[1]` they run one at a time.

## Guided 4 — `Retries.scala`
```
failing 2 time(s): total = 500500
failing 3 time(s): JOB FAILED - Job aborted due to stage failure: Task 2 in stage 0.0 failed 3 times, most recent failure: Lost task 2.2 in st…
```

## Independent A — `Estimate.scala` (a calculation, not a measurement)
| data | 1 machine | 10 | 100 | 1,000 |
|---|---|---|---|---|
| 1 TB | 33.3 minutes | 3.3 minutes | 20.0 seconds | 2.0 seconds |
| 10 TB | 5.6 hours | 33.3 minutes | 3.3 minutes | 20.0 seconds |
| 100 TB | 2.3 days | 5.6 hours | 33.3 minutes | 3.3 minutes |

## Independent B — `TopAccounts.scala`
```
+-------+--------+------------+
|account|   total|transactions|
|NW-5483|331188.0|        1200|
|NW-4966|331176.0|        1200|
|NW-4449|331164.0|        1200|
|NW-3932|331152.0|        1200|
|NW-3415|331140.0|        1200|
```
The totals are evenly spread because the generator produces regular, synthetic values.

## Independent C — two sizes
| rows | plain Scala stream | Spark local[2] |
|---|---|---|
| 1,000,000 | 0.9 s | 11.6 s |
| 6,000,000 | 2.5 s | 19.2 s |

Plain Scala's time grows roughly in proportion to the data. Spark's time is mostly fixed overhead at these sizes: 6× the data took less than 2× the time. On one two-core machine plain Scala still wins. Spark's advantage appears when the work is divided across many machines, or when the data doesn't fit on one.
