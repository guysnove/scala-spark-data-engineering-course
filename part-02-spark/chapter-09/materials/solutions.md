# Chapter 9 — Solutions

All outputs below come from real runs on the course machine on 28 November 2026:
- Spark 4.2.1 standalone cluster: 2 workers with 1 core and 1.2 GB each
- 2 CPU cores
- Java 21

Code is in `code/solutions` (run it from `code/spark-internals`) and in `code/spark-internals`. The logs are in `verification/`.

## Guided 1 — predict jobs, stages and tasks (`JobsStagesTasks.scala`)
```
map + filter + count                             jobs 1  stages 1  tasks 4
map + reduceByKey + collect                      jobs 1  stages 2  tasks 8
map + reduceByKey(8) + sortByKey + collect       jobs 2  stages 4  tasks 25
```
- `sortByKey` runs an extra sampling job to choose its range boundaries.
- In spark-shell, `picked.count()` returned 33.
- The reduceByKey job shuffled 872 bytes; you can see this in the UI.

## Guided 2 — broadcast off
| | broadcast (default) | `autoBroadcastJoinThreshold=-1` |
|---|---|---|
| Shuffle write of the stage that scans the sales | 7.7 KB | 33.0 MB |
| Join | BroadcastHashJoin | SortMergeJoin (Exchange + Sort on both sides) |

## Guided 3 — one core
`8 tasks on 1 executor(s) with 1 core each: 16.5 s`. The 8 tasks ran one after another on one slot.

## Guided 4 — idle timeout 30 s
```
burst 1: 6 tasks …  + executor 0 added … + executor 1 added … job 0 ended
idle for 25 s
burst 2: 6 tasks …  job 1 started … job 1 ended
```
- No executors were removed: the 25 s pause is shorter than the 30 s timeout.
- No new executors were needed, so burst 2 did not wait for start-up.
- Burst 2 took about 9 s here, against about 22 s in the 10 s-timeout run, where it had to wait for new executors.

## Independent A — tasks per executor (`PerExecutor.scala`)
```
40 stores
executor 0   tasks   4   task time   10.7 s
executor 1   tasks   1   task time    8.5 s
```
Executor 0 took the extra small tasks because it was free first.

## Independent B — a cheaper average (`Average.scala`)
```
groupByKey       16.2 s   shuffle write    364.2 KB
aggregateByKey    3.2 s   shuffle write     15.8 KB
same answer: true; P002 average 2.000
```
`aggregateByKey` sends one (sum, count) pair per product per partition, not every value.

## Independent C — find the straggler (`Skew.scala`)
```
stage 1: 8 tasks, task time min 206 ms, median 586 ms, max 8,081 ms
   partition 0:  8,081 ms, 1,824,242 records read
   partition 1:  1,388 ms,    24,242 records read
```
- Partition 0 got the "BIG" key, which holds 90% of the data. One task does most of the work while the others wait.
- Fixes:
  - Combine before the shuffle, with `reduceByKey`/`aggregateByKey`.
  - Salt the hot key: add a random suffix, aggregate, then aggregate again.
  - With DataFrames, AQE's skew-join handling.
