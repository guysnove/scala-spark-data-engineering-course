# Chapter 9 Workbook — Apache Spark Architecture and Internals

Video: `Chapter_09_Apache_Spark_Architecture_and_Internals.mp4`. Code: `code/spark-internals` (Generate, Anatomy, Lazy, Dependencies, Pipeline, Scheduling, Recovery, Allocation, Listeners), `code/solutions`. Spark 4.2.1 · Scala 2.13.18 · Java 21 · sbt 1.13.1 — **Scala API only**.

## Learning objectives
Spark applications · driver · executors · cluster managers · SparkSession and SparkContext · jobs, stages, tasks · DAGs · transformations and actions · lazy evaluation · narrow and wide dependencies · shuffling · lineage and fault recovery · task scheduling · executor allocation · the Spark UI and History Server · reading execution metrics (UI and SparkListener).

## Setting up a cluster on one machine
1. Download `spark-4.2.1-bin-hadoop3.tgz` and its `.sha512` from https://spark.apache.org/downloads.html. Check it: `sha512sum -c spark-4.2.1-bin-hadoop3.tgz.sha512` (Windows: `Get-FileHash -Algorithm SHA512`).
2. Unpack it and set `SPARK_HOME` to the folder.
3. Optional: quieter logs with `cp $SPARK_HOME/conf/log4j2.properties.template $SPARK_HOME/conf/log4j2.properties`, then set `rootLogger.level = warn`.
4. Start the cluster: `scripts/start-cluster.sh` (Linux/macOS). On Windows, run the same classes with `bin\spark-class org.apache.spark.deploy.master.Master`, then `bin\spark-class org.apache.spark.deploy.worker.Worker spark://localhost:7077` (or use WSL).
5. Open the web UIs:
   - Master UI: http://localhost:8080
   - Worker UIs: :8081 and :8082
   - Application UI: :4040 while an application runs
   - History Server: http://localhost:18080
6. Package and submit:
```
sbt package
$SPARK_HOME/bin/spark-submit --master spark://localhost:7077 --properties-file spark.conf \
  --class internals.Generate target/scala-2.13/spark-internals_2.13-1.0.jar
```
The Spark dependency is `"provided"`, because the cluster already has Spark.

## Vocabulary
| Term | Meaning |
|---|---|
| driver | runs `main`; plans (DAGScheduler) and hands out tasks (TaskScheduler) |
| executor | a JVM process on a worker; runs tasks for ONE application; holds cache and shuffle files |
| cluster manager | grants resources: standalone, YARN, Kubernetes (local mode = no cluster) |
| job | the work of one action (Spark 4's adaptive execution may split it into several) |
| stage | a part of a job with no shuffle inside; cut at every wide dependency |
| task | one stage's work on one partition |
| narrow / wide | output partition needs one / all input partitions |
| lineage | the recipe used to recompute lost partitions |
| AQE | adaptive query execution: re-plans at each shuffle using real sizes |

## Real results (course machine: 2 cores, shared with other work)
| Run | Result |
|---|---|
| Anatomy | driver, executor 0 and executor 1 run in three different processes |
| Lazy | 4 transformations: 0 jobs; `count()` ≈20 s and 3 jobs; `inferSchema` read: 2 jobs |
| Dependencies | reduceByKey shuffled 3.4 KB; groupByKey 210.3 KB; same answer |
| Pipeline, AQE off | 5 jobs, 200 + 200 + 44 tasks after the scan, ≈53 s |
| Pipeline, AQE on | 7 jobs, 1 task per post-shuffle stage, 1 output file, ≈36 s |
| Pipeline, no broadcast | scan stage shuffle write 33.0 MB (vs 7.7 KB); SortMergeJoin |
| Scheduling | 8 tasks / 2 slots ≈8.4 s; 5 tasks ≈6.5 s; 8 tasks / 1 core ≈16.5 s |
| Recovery | executor 1 crashed; FetchFailed; map stage attempt 1 re-ran 2 tasks; correct result |
| Allocation (idle 10 s) | executors 0 and 1 removed in the pause, 2 and 3 added for burst 2 |

## Troubleshooting
| You see | Meaning or fix |
|---|---|
| `WARNING: Using incubator modules: jdk.incubator.vector` | harmless |
| `NativeCodeLoader: Unable to load native-hadoop library` | harmless |
| `Initial job has not accepted any resources` | no free cores or memory on the workers; check the master UI, or lower `--executor-memory` |
| `ClassNotFoundException: internals.X` | run `sbt package` first; check the class name and the JAR path |
| Application not in the History Server | `spark.eventLog.enabled` was off, or the event log directory differs |
| `FetchFailed` in the logs | map outputs were lost (dead executor); Spark recomputes them |
