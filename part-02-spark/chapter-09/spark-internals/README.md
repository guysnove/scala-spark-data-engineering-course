# spark-internals (Chapter 9)

A Spark application packaged with sbt and submitted to a Spark standalone cluster. Spark is `"provided"`.

1. Install Spark 4.2.1 (`spark-4.2.1-bin-hadoop3`), set `SPARK_HOME`, run `scripts/start-cluster.sh`.
2. `sbt package`
3. `S="$SPARK_HOME/bin/spark-submit --master spark://localhost:7077 --properties-file spark.conf"; J=target/scala-2.13/spark-internals_2.13-1.0.jar`
4. Run the programs:

| Command | What it does |
|---|---|
| `$S --class internals.Generate $J` | 3,000,000 synthetic sales lines (`data/sales`) and 40 stores (`data/stores`) |
| `$S --class internals.Anatomy $J` | driver and executor process ids |
| `$S --class internals.Lazy $J` | transformations vs actions, `explain()` |
| `$S --class internals.Dependencies $J` | narrow and wide dependencies, reduceByKey vs groupByKey |
| `$S --class internals.Pipeline $J` | the revenue report; add `--conf spark.sql.adaptive.enabled=false` or `--conf spark.sql.autoBroadcastJoinThreshold=-1` |
| `$S --class internals.Scheduling $J 8` | task timeline; add `--total-executor-cores 1` |
| `$S --class internals.Recovery $J` | a SIMULATED executor crash and lineage-based recovery |
| `$S --conf spark.dynamicAllocation.enabled=true --conf spark.dynamicAllocation.shuffleTracking.enabled=true --conf spark.dynamicAllocation.minExecutors=0 --conf spark.dynamicAllocation.executorIdleTimeout=10s --class internals.Allocation $J` | dynamic allocation |

5. `scripts/stop-cluster.sh` when done.
