# Chapter 8 Workbook — Distributed Computing and Apache Spark Fundamentals

Video: `Chapter_08_Distributed_Computing_and_Apache_Spark_Fundamentals.mp4`. Code: `code/spark-fundamentals` (Generate, SingleMachine, Distributed, Partitions, FaultTolerance, Formats, Caching), `code/solutions`. Spark 4.2.1 · Scala 2.13.18 · Java 21 · sbt 1.13.1 — **Scala API only**.

## Learning objectives
Single-machine limits · big data (5 Vs) · distributed systems · nodes, clusters, driver, executors, cluster managers · parallel processing (Amdahl) · distributed memory and caching · partitioning · vertical vs horizontal scaling · data locality · network cost and shuffles · fault tolerance through lineage and retries · Hadoop, HDFS, YARN, MapReduce · Spark vs MapReduce · Spark components and use cases · the Spark UI.

## Running Spark from sbt (Java 17+)
```scala
libraryDependencies += "org.apache.spark" %% "spark-sql" % "4.2.1"
run / fork := true
run / javaOptions ++= Seq("-Xmx1536m", "--add-opens=java.base/java.lang=ALL-UNNAMED", "--add-opens=java.base/java.nio=ALL-UNNAMED",
                          "--add-opens=java.base/sun.nio.ch=ALL-UNNAMED", "--add-opens=java.base/java.util=ALL-UNNAMED")
```
```scala
val spark = SparkSession.builder().appName("x").master("local[2]").getOrCreate()   // local[N] = N task slots
… spark.stop()
```

## Vocabulary
| Term | Meaning |
|---|---|
| driver | runs `main`, plans the job, collects results |
| executor | a process that runs tasks and holds cached data |
| task | the work on one partition |
| partition | one piece of a dataset, processed independently |
| shuffle | moving rows between partitions (network + disk) — the expensive step |
| lineage | the recipe of transformations; used to recompute lost partitions |
| transformation / action | lazy description (map, filter, groupBy) / triggers execution (collect, count, write) |
| HDFS block / replica | 128 MB piece of a file / one of 3 copies on different DataNodes |

## Real results from the course machine (2 cores, also busy with other work)
| Run | Result |
|---|---|
| Generate | 6,000,000 rows, 8 partitions → 8 part files of 33.5 MB (258 MB) |
| SingleMachine load-all | `OutOfMemoryError: Java heap space` after loading 6,000,000 lines |
| SingleMachine stream | ≈2.5 s, one thread |
| Distributed local[1] / local[2] | ≈16.5 s / ≈19.2 s; 3 input partitions; same totals |
| Spark UI | stage 0: 257.7 MiB in, 3 tasks PROCESS_LOCAL, shuffle write 1,525 B (18 partial rows) |
| Partitions | 4 partitions × 3 records, tasks 0–3; lineage ParallelCollectionRDD → map → filter |
| FaultTolerance | partition 2 fails on attempt 0, succeeds on attempt 1; total 500,500 |
| Formats | CSV 268.1 MB vs Parquet 68.1 MB; one-column sum ≈5 s vs ≈0.8 s |
| Caching | counts ≈4–10 s uncached → ≈0.7–1.3 s cached; 60.3 MB in memory |

## Troubleshooting
| You see | Meaning / fix |
|---|---|
| `WARN Utils: … resolves to a loopback address` | harmless in local mode |
| `WARN NativeCodeLoader: Unable to load native-hadoop library` | harmless |
| `IllegalAccessError` / `InaccessibleObjectException` at start-up | add the `--add-opens` javaOptions |
| `OutOfMemoryError: Java heap space` | too much in one JVM: avoid big `collect`, more partitions, more memory |
| `SparkUI could not bind on port 4040` | another app is running; Spark uses 4041 |
| `Job aborted due to stage failure: Task … failed N times` | read the first exception; retries can't fix bugs |
