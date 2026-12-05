# Production records (resumable)

Updated as work happens. Nothing here is marked done unless it was actually done.

## Environment (2026-11-23)
- [x] Network: Maven Central (`repo.maven.apache.org`; `repo1.maven.org` returns HTTP 429 to this machine), Apache downloads, Docker Hub, MCR: reachable.
- [x] sbt 1.13.1 launcher from Maven Central; repositories set to `repo.maven.apache.org` (`~/.sbt/repositories`).
- [x] Spark 4.2.1 + Delta 4.4.1 + Scala 2.13.18 + JDK 21: a job ran locally, wrote and read a Delta table.
- [x] VS Code (code-server) with Scala highlighting (TextMate grammar packaged locally).
- [x] Metals 1.72.0 (server 1.6.9, Bloop 2.1.2) installed 2026-11-28 after the user allowed `openvsx.eclipsecontent.org`; imports the sbt build and compiles. Needs the proxy JVM options and a coursier mirror (`~/.config/coursier/mirror.properties`: repo1 → repo.maven.apache.org).
- [x] GitHub repository: https://github.com/guysnove/scala-spark-data-engineering-course (created by the user 2026-11-28; first push 2026-11-28).
- [x] Azure subscription (free account, created by the user 2026-12-01; $200 credit, course cap $100) and Databricks workspace `dbw-scala-course` (2026-12-01). Chapters 26–30 must finish within the credit window (~31 Dec).

## Chapters
| # | Title | Script | Code run | Exercises + solutions | Video rendered | Video checked | Duration |
|---|---|---|---|---|---|---|---|
| 1 | Introduction to Programming, Data Engineering, and Big Data | done | done (real runs; see materials/verification) | done (4 guided, 3 independent, 8 quiz) | done 2026-11-28 (chapter markers added 2026-11-28) | stills + frames checked; 25 chapter markers | 137.6 min |
| 2 | Development Environment and Scala Fundamentals | done (143 scenes) | done (VS Code + Metals real; installs on Windows/macOS shown as instructions) | done (4 guided, 2 independent, 8 quiz) | done 2026-11-28 | stills + frames checked; 25 chapter markers | 113.4 min |
| 3 | Control Flow, Functions and Problem Solving | done | done | done | done 2026-11-28 | stills + frames checked; 20 chapter markers | 73.7 min |
| 4 | Object-Oriented Programming with Scala | done (103 scenes) | done (all real, incl. VS Code debugger in Ledger.process) | done (4 guided, 3 independent, 8 quiz) | done 2026-11-28 | stills + frames checked; 18 chapter markers | 70.2 min |
| 5 | Scala Collections and Functional Programming | done (101 scenes) | done (all real, incl. performance measurements) | done (4 guided, 3 independent, 8 quiz) | done 2026-11-28 | stills + frames checked; 29 chapter markers | 65.4 min |
| 6 | Advanced Scala Programming and Type-Safe Applications | done (93 scenes) | done (all real, incl. race condition and Scala 3) | done (4 guided, 3 independent, 8 quiz) | done 2026-11-28 | stills + frames checked; 27 chapter markers | 56.9 min |
| 7 | Professional Scala Engineering (Major Project 1) | done (106 scenes) | done (all real; GitHub steps documented) | done (4 guided, 3 independent, 8 quiz) | done 2026-11-28 | stills + frames checked; 27 chapter markers | 56.5 min |
| 8 | Distributed Computing and Apache Spark Fundamentals | done (74 scenes) | done (Spark 4.2.1 local mode, Spark UI; clusters documented) | done (4 guided, 3 independent, 8 quiz) | rendered 46.1 min, 20 markers, 0 decode errors | frames checked | delivered |
| 9 | Apache Spark Architecture and Internals | done (98 scenes) | done (real Spark 4.2.1 standalone cluster: master, 2 workers, History Server; multi-machine/YARN/K8s documented) | done (4 guided, 3 independent, 8 quiz) | rendered 71.5 min, 25 markers, 0 decode errors | frames checked | delivered |
| 10 | RDDs, DataFrames and Datasets | done (80 scenes) | done (all real, local[2]; compile error in VS Code; Storage tab) | done (4 guided, 3 independent, 8 quiz) | rendered 55.1 min, 19 markers, 0 decode errors | frames checked | delivered |
| 11 | Reading, Writing and Managing Data | done (73 scenes) | done (all real, local[2]; H2 over JDBC; cloud storage documented) | done (4 guided, 3 independent, 8 quiz) | rendered 48.2 min, 20 markers, 0 decode errors | frames checked | delivered |
| 12 | Advanced Spark Transformations, Joins and Window Functions | done (61 scenes) | done (Spark 4.2.1, ANSI on; 3 unit tests pass; synthetic claims) | done (4 guided, 3 independent, 8 quiz) | rendered 40.4 min, 15 markers, 0 decode errors | frames checked | delivered |
| 13 | Spark SQL, Delta Lake and Lakehouse Foundations | done (100 scenes) | done (Spark 4.2.1 + Delta Lake 4.4.1, Hive metastore; cloud storage and other table formats documented) | done (4 guided, 3 independent, 8 quiz) | rendered 60.9 min, 21 markers, 0 decode errors | frames checked | delivered |
| 14 | Advanced SQL, Data Modeling and Data Warehousing | done (82 scenes) | done (Spark 4.2.1 + Delta 4.4.1 star schema, SCD1/2, 3 fact types, marts; Inmon/Data Vault documented) | done (4 guided, 3 independent, 8 quiz) | done 2026-11-29 | stills + frames checked; 14 chapter markers | 50.4 min |
| 15 | Advanced Data Ingestion and Integration | done (74 scenes) | done (files gz/bz2/zip, local REST API with auth/429/503, H2 JDBC full+incremental, Delta CDF, streaming file arrival; log-based CDC documented) | done (4 guided, 3 independent, 8 quiz) | done 2026-11-29 | stills + frames checked; 13 chapter markers | 41.3 min |
| 16 | Data Quality, Validation and Data Contracts | done (69 scenes) | done (contract-driven validator, quarantine, reconciliation, checks/thresholds/gate, alerts, compatibility, repair/release, Delta CHECK; external DQ tools documented) | done (4 guided, 3 independent, 8 quiz) | done 2026-11-29 | stills + frames checked; 18 chapter markers | 46.8 min |
| 17 | Enterprise ETL/ELT and Data Pipeline Architecture | done (68 scenes) | done (config-driven bronze/silver/gold pipeline: mapping-driven silver, Kahn ordering, idempotent writes, failure/blocked/resume, backfill, late data, reprocess, audit, lineage; streaming/Lambda/Kappa documented) | done (4 guided, 3 independent, 8 quiz) | done 2026-11-29 | stills + frames checked; 19 chapter markers | 45.3 min |
| 18 | Incremental Processing, CDC, Delta Lake, and Historical Data | done (61 scenes) | done (CDC feed with duplicates/shuffle/late/split txn/schema change; guarded MERGE, tombstones, SCD1+2 with history correction, crash recovery, snapshot diff, full-recompute verification, OPTIMIZE/VACUUM/time travel; Debezium/RESTORE documented) | done (4 guided, 3 independent, 8 quiz) | done 2026-11-29 | stills + frames checked; 20 chapter markers | 41.5 min |
| 19 | Workflow Orchestration and Scheduling | done (66 scenes) | done (Apache Airflow 3.3.2 standalone orchestrating 5 Scala/Spark jobs: sensor, branch, retries, timeouts, pool, backfill, clear/recover, alerts, UI; Databricks Jobs documented) | done (4 guided, 3 independent, 8 quiz) | done 2026-11-29 | stills + frames checked; 16 chapter markers | 40.5 min |
| 20 | Building Reusable Enterprise Data Engineering Frameworks (Major Project 2) | done (69 scenes) | done (config-driven framework `fw`: spec + validation, environments and secrets, incremental readers (file manifest, JDBC watermark), modules incl. custom class, rules + quarantine, idempotent writers, reconciliation, commit-last, failure isolation, reprocess, status, JSON logs, catalog, 8 ADRs, 5 tests) | done (4 guided, 3 independent, 8 quiz) | done 2026-11-29 | stills + frames checked; 20 chapter markers | 40.9 min |
| 21 | Partitions, Shuffling, and Distributed Execution | done (77 scenes) | done (perf: SparkListener task metrics; partitions, scheduling timeline, narrow/wide, partial aggregation, repartition/coalesce, skew 4 ways (SMJ, salting, AQE skew join, broadcast), spill, pruning, small files, History Server UI; project slow vs fast pipeline, identical output) | done (4 guided, 3 independent, 8 quiz) | done 2026-11-29 | stills + frames checked; 19 chapter markers | 57.1 min |
| 22 | Catalyst, Spark Query Plans, and Performance Engineering | done (72 scenes) | done (opt: 4 plans, folding/pushdown/pruning benchmarked, ANALYZE TABLE + CBO estimates, 5 join strategies + hints, AQE SMJ->BHJ, storage forms Java/Kryo, cache vs recompute, GC, checkpoint/localCheckpoint, OOM at 1 GB with maxResultSize guard, History Server UI; project 6.3x faster, verified identical) | done (4 guided, 3 independent, 8 quiz) | done 2026-11-29 | stills + frames checked; 18 chapter markers | 51.3 min |
| 23 | Kafka and Spark Structured Streaming | done (63 scenes) | done (Kafka 4.4.0 KRaft broker; Scala producer/consumers, groups, lag; Structured Streaming from Kafka; output modes with MemoryStream; validation pipeline with valid/quarantine/windowed sinks; crash + checkpoint recovery, exactly-once verified; live run with monitoring listener) | done (4 guided, 3 independent, 8 quiz) | done 2026-11-29 | stills + frames checked; 15 chapter markers | 41.2 min |
| 24 | Advanced Streaming, Stateful Processing, and Reliability (Major Project 3) | done (52 scenes) | done (transaction monitoring: 5 queries; dedupe within watermark; stream-static + stream-stream joins; flatMapGroupsWithState rules with timeouts; idempotent Delta MERGE + notifier with retries/idempotency key; MERGE conflict retries; crash replay + supervised restart, reconciled; RocksDB vs HDFS state; throughput limits; metrics + health) | done (4 guided, 3 independent, 8 quiz) | done 2026-11-29 | stills + frames checked; 14 chapter markers | 34.4 min |
| 25 | Testing and Maintaining Production Scala/Spark Pipelines | done (60 scenes) | done (claims pipeline bronze/silver/quarantine/gold on Delta; ScalaTest suites: unit, contract/schema, property (seeded), streaming (MemoryStream), data quality, integration + incremental + idempotent re-run, golden regression; Slow tag; JUnit reports; bin/ci.sh; three deliberate breaks and which tests caught them; structured logs; review checklist; debt register; case study PHE Oct 2020) | done (4 guided, 3 independent, 8 quiz) | done 2026-11-29 | stills + frames checked; 14 chapter markers | 37.0 min |
| 26 | Azure Databricks, ADLS Gen2, and Enterprise Cloud Data Platforms | done (76 scenes) | done (real Azure: resource group; ADLS Gen2 via managed identity + RBAC; Premium workspace without NAT gateway; Unity Catalog credential, locations, dev/prod catalogs, volumes; DBR 18 LTS JAR jobs dev/prod/bench, 6 paid runs shown from Jobs API records + delivered driver logs; Delta history; serverless SQL warehouse; Azure SQL free offer over JDBC with measured bulk-copy benchmark. Documented only: Synapse, Key Vault scope, private networking. Cost estimated: Cost Management API returned 429) | done (4 guided, 3 independent, 8 quiz) | done 2026-12-04 (video engine rebuilt after workstation reset) | stills + frames + A/V sync checked; 14 chapter markers | 48.3 min |
| 16 | | | | | | | |
| 17 | | | | | | | |
| 18 | | | | | | | |
| 19 | | | | | | | |
| 20 | | | | | | | |
| 21 | | | | | | | |
| 22 | | | | | | | |
| 23 | | | | | | | |
| 24 | | | | | | | |
| 25 | | | | | | | |
| 27 | | | | | | | |
| 28 | | | | | | | |
| 29 | | | | | | | |
| 30 | | | | | | | |


2026-11-28: the user chose to keep chapters at roughly 60–80 minutes (all required parts present) rather than expanding each to 2 h.
