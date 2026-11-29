# Chapter 23 — Verification record (29 November 2026)

## Environment
- Linux, 2 cores (shared with video rendering); OpenJDK 21; sbt 1.13.1; Scala 2.13.18
- Apache Kafka 4.4.0 broker, single node, KRaft combined mode (broker + controller), started from the official Maven artifacts (`kafka_2.13`, `kafka-tools`), 512 MB heap
- Spark 4.2.1 `local[2]` with `spark-sql-kafka-0-10` 4.2.1 and `kafka-clients` 3.9.2
- VS Code (code-server) 1.117 with Metals for code screenshots

## Performed (everything shown is real output)
Broker start; topic create/describe; producer (3 runs of synthetic events, 16,000 in total by the end); offsets; console consumer; a two-member consumer group and its lag; `FirstStream`; `Modes`; the pipeline: available-now run (5,000 reconciled), a simulated crash (JVM halt) after 2 micro-batches, inspection of checkpoint offsets/commits, recovery (10,000 reconciled, 0 duplicates), a live run with a producer at 50 events/s (16,000 reconciled); consumer-group list; solutions A–C; broker stop. Logs: `chapter_runs.log`, `solutions_run.log`.

## Not performed (documented only)
- Multi-broker clusters, replication factor 3, min.insync.replicas, rack awareness, security (TLS/SASL), Schema Registry: described, not run.
- Managed Kafka services and Azure Event Hubs: not used (Azure stays documented-only until a subscription and spending limit are agreed; Chapter 26).
- Continuous trigger, Delta Lake as streaming sink: described only.
- The Spark UI's Structured Streaming tab: described, not captured.
- Case study (LinkedIn, 2013) reported from the published article.

## Findings recorded honestly
- **Dependency downloads.** Maven Central requests intermittently failed through the proxy; coursier cached the failures as `.error` markers and sbt then reported success with jars missing (e.g. `kafka-clients`, `kafka-storage`, `spark-sql-kafka`), causing compile errors and "Failed to find data source: kafka". The markers were removed and the missing jars fetched directly from Maven Central, then builds re-resolved.
- **Disk space.** The session's disk allowance filled up during this chapter; regenerable data from Chapters 21–22 and intermediate render files of delivered chapters were deleted. No delivered material was affected.
- **Broker setup fixes.** Kafka 4 logs with Log4j 2 (the first config used Log4j 1 syntax); `StorageTool format --standalone` conflicts with `controller.quorum.voters`, so the static form is used.
- **Producer.** The first version waited for every send synchronously (5,000 events in 35.6 s in a trial); it now sends asynchronously and waits for all acknowledgements at the end (1.7 s).
- **Consumer group demo.** The first version polled two consumers from one thread, so one member got all partitions. It was rewritten with one thread per consumer and re-captured *after* the project runs, which is why the group's log-end offsets (4,624, 4,429) exceed the first 5,000 events; the video says so. Partition 0 has no committed offset because consumer 1 stopped (demo limit) before reading it.
- **Live run.** The first live attempt started the producer before the pipeline, so the "live" run just caught up a backlog; it was redone with the pipeline started first. In the redo, the capture's wait loop matched its own command line and was stopped by hand after the pipeline had finished; the pipeline's log was then appended to the record (noted in the log).
- **First Independent A.** The first version compared event time with the Kafka timestamp, which is wall-clock time while event times are synthetic (a meaningless ~7.7-hour "delay"); it was replaced by lateness relative to the running maximum event time in arrival order.
- **First Independent B.** The first version reported input rows (13,000) as "published"; it now counts what is on the output topic (319).
- **Output modes.** In complete mode, an event behind the watermark was still counted (complete mode keeps all state); the video explains this.
- The `MemoryStream` test source is an internal Spark API (`org.apache.spark.sql.execution.streaming.runtime` in 4.2), labelled in the code.

## Data and sources
All data synthetic. Case study: Jay Kreps, "The Log…", LinkedIn Engineering, 2013.
