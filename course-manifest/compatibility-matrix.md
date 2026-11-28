# Version compatibility matrix

Checked on 2026-11-23 against Maven Central, the Delta Lake release notes and the Databricks Runtime release notes.
Every version below was resolved and (for the local environment) run on the course machine.

## 1. Local development (VS Code, sbt, `local[*]` Spark)

| Component | Version | Why this one | Verified |
|---|---|---|---|
| JDK | OpenJDK 21 (21.0.12) | Spark 4.x needs Java 17+; Databricks Runtime 18/19 run JDK 21 | `java -version` |
| Scala | 2.13.18 | Spark 4.2.1 is built with Scala 2.13.18; Spark 4.x is Scala 2.13 only | ran a Spark job |
| sbt | 1.13.1 | latest sbt 1.x; sbt 2.x (2.1.1) changes the build language to Scala 3, and plugins we use target 1.x | `sbt run` |
| Apache Spark | **4.2.1** | the newest Spark that Delta Lake supports (see note) | ran a job, `spark.version` |
| Delta Lake | 4.4.1 (`io.delta:delta-spark_2.13`) | "built for Apache Spark 4.2.0, 4.1.0 and 4.0.1" (release notes) | wrote and read a Delta table |
| ScalaTest | 3.2.20 | latest stable (3.3.0 is a snapshot) | resolved |
| Kafka broker | 4.4.0 (KRaft, no ZooKeeper) | latest Apache Kafka | Chapter 23 |
| Kafka client (via Spark) | 3.9.2 (from `spark-sql-kafka-0-10_2.13:4.2.1`) | Spark's own choice; 3.9 clients talk to 4.x brokers | Chapter 23 |
| Parquet / ORC / Avro | 1.17.0 / 2.3.0 / 1.12.1 (bundled with Spark 4.2.1) | | Chapter 11 |
| Apache Airflow | 3.4.0 (pip) | latest | Chapter 19 |
| VS Code | code-server 4.117 (VS Code 1.117 in the browser) + Scala syntax | see note on Metals | screenshots |

**Note — why not Spark 4.3.0?** Spark 4.3.0 is released and Databricks Runtime 19 uses it, but no Delta Lake
release is built for Spark 4.3 yet (Delta 4.4.1 supports 4.2, 4.1, 4.0). Mixing them risks binary
incompatibilities. Chapter 13 shows this decision; the course moves to 4.3 when Delta supports it.

## 2. Azure Databricks (deployment target)

| Component | Databricks Runtime 18 LTS (chosen) | Databricks Runtime 19 (newest, not LTS) |
|---|---|---|
| Apache Spark | 4.1.0 | 4.3.0 |
| Scala | 2.13.16 | 2.13.18 |
| JDK | Zulu 21 | Zulu 21 (JDK 17 removed) |
| Delta Lake | 4.2.0 | 4.2.0 |
| Status | LTS since 2026-07-23 | GA since 2026-07-23 |

We deploy to **18 LTS**: long-term support is what production teams choose. JARs built for Databricks
compile against Spark 4.1.0 and Delta 4.2.0 with `% "provided"` (the cluster supplies them), Scala 2.13.

## 3. Rules that prevent dependency conflicts

1. One Scala binary version everywhere (`_2.13`). Never mix `_2.12` and `_2.13` artifacts.
2. Spark and Delta come from the cluster on Databricks: mark them `provided`; never bundle them in the JAR.
3. Match the Spark minor version to the target runtime (4.1 for DBR 18 LTS). Local can be newer only in local-only code.
4. Use `sbt dependencyTree` / `evicted` to see conflicts; shade (sbt-assembly) only what the cluster doesn't provide.
