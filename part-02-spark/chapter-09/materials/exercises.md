# Chapter 9 — Exercises

Setup (once): unpack `spark-4.2.1-bin-hadoop3`, set `SPARK_HOME`, then in `code/spark-internals`:
```
scripts/start-cluster.sh          # master :8080, 2 workers, History Server :18080
sbt package
$SPARK_HOME/bin/spark-submit --master spark://localhost:7077 --properties-file spark.conf --class internals.Generate target/scala-2.13/spark-internals_2.13-1.0.jar
```
Below, `SUBMIT` means `$SPARK_HOME/bin/spark-submit --master spark://localhost:7077 --properties-file spark.conf`.
Solutions: `code/solutions` (run them from `code/spark-internals`, so `data/` is found) and `solutions.md`.

## Guided 1 — Predict jobs, stages and tasks (done together in the video)
In `$SPARK_HOME/bin/spark-shell --master spark://localhost:7077 --properties-file spark.conf`:
```scala
val nums = sc.parallelize(1 to 100, 4)
nums.map(_ * 2).filter(_ % 3 == 0).count()
nums.map(n => (n % 5, n)).reduceByKey(_ + _).collect()
```
Before each action, write down: jobs, stages, tasks. Check on http://localhost:4040.

## Guided 2 — Turn the broadcast join off (done together)
```
SUBMIT --class internals.Pipeline target/scala-2.13/spark-internals_2.13-1.0.jar
SUBMIT --conf spark.sql.autoBroadcastJoinThreshold=-1 --class internals.Pipeline target/scala-2.13/spark-internals_2.13-1.0.jar
```
Compare the stage tables: how many stages read the sales data, how much is shuffled, and which join appears in the SQL plan?

## Guided 3 — Fewer cores (done together)
`SUBMIT --total-executor-cores 1 --class internals.Scheduling …jar 8`. Predict the time, then explain the timeline.

## Guided 4 — Keep executors longer
```
SUBMIT --conf spark.dynamicAllocation.enabled=true --conf spark.dynamicAllocation.shuffleTracking.enabled=true \
       --conf spark.dynamicAllocation.minExecutors=0 --conf spark.dynamicAllocation.executorIdleTimeout=30s \
       --class internals.Allocation target/scala-2.13/spark-internals_2.13-1.0.jar
```
Predict first: are executors removed during the 25-second pause? Are new ones started for burst 2?

## Independent A — Tasks per executor
Write a `SparkListener` that records, per executor, the number of tasks and their total duration (`onTaskEnd`, `taskInfo.executorId`, `taskInfo.duration`). Use it on `spark.read.option("header","true").csv("data/sales").groupBy("store").count().count()`.

## Independent B — A cheaper average
Average quantity per product (column 3 = product, column 4 = quantity, skip returns) with `groupByKey`, then with `aggregateByKey((0L, 0L))(…)`. Measure the shuffle write of each with a listener (`stageInfo.taskMetrics.shuffleWriteMetrics.bytesWritten`).

## Independent C — Find the straggler
`sc.parallelize(0 until 2000000, 8).map(i => (if (i % 10 != 0) "BIG" else s"k${i % 99}", i.toLong))`, then `groupByKey(8)`. Record task durations and `shuffleReadMetrics.recordsRead` per task. Which task is slow, and why? How would you fix it?
