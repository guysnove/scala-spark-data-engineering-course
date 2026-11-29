# Chapter 24 — Verification record (29 November 2026)

## Environment
- Linux, 2 cores (shared with video rendering); OpenJDK 21; sbt 1.13.1; Scala 2.13.18
- Kafka 4.4.0 single-node KRaft broker (from Maven artifacts); kafka-clients 3.9.2
- Spark 4.2.1 `local[2]`, spark-sql-kafka-0-10 4.2.1, Delta Lake 4.4.1; 5 concurrent streaming queries
- VS Code (code-server) 1.117 with Metals for code screenshots

## Performed (everything shown is real output)
Topics and reference data; three generator runs (18,425 messages in total); the monitoring system: available-now run, a simulated JVM crash in the rules query's batch 3 after alerts were merged and notified, checkpoint inspection, recovery, a simulated query failure in batch 6 with a supervised restart; Verify after each stage (transactions reconciled exactly once every time; alerts and notifier deliveries distinct); health check; metrics file; state-store benchmark (HDFS-backed vs RocksDB, 600,000 keys); throughput with maxOffsetsPerTrigger 1,000 vs 20,000; solutions A–C.

## Not performed (documented only)
- Multi-broker Kafka, schema registry, cloud object storage for checkpoints, managed streaming services, Azure Event Hubs: described only (Azure stays documented-only until a subscription and spending limit are agreed; Chapter 26).
- transformWithState (Spark 4's newer stateful API): not used; flatMapGroupsWithState is.
- No real alerting service was called: the notifier writes to a local file (`logs/notifier/received.jsonl`) and simulates transient failures.
- Case study (AWS Kinesis, Nov 2020) reported from AWS's published summary.

## Findings recorded honestly
- **Concurrent table creation.** In the first trial, two queries created `lake/alerts` at the same moment and Delta raised a ProtocolChangedException; the sink tables are now created up front by `MakeAccounts`.
- **Concurrent MERGEs.** `rules` and `blocked` MERGE into the same table; Delta's optimistic concurrency raised ConcurrentAppendException (in the second trial the `rules` query failed and was restarted by the supervisor). A retry with exponential backoff was added; the recorded runs show those retries succeeding.
- **Duplicate MERGE source keys.** A trial produced duplicate alert rows: one transaction matched two card blocks (the generator reused blocked accounts across runs), and a MERGE inserts every unmatched source row. Fixed by de-duplicating alerts by id before the MERGE, and by giving each generator run its own blocked accounts.
- **Burst rule false positives.** Early rule versions (6 in 60 s, then 5 in ±10 s) fired on random traffic and late events; the final rule is 5 transactions within the 2 seconds up to and including the current one. Recorded runs: exactly one burst alert per planted burst.
- **Dead-letter duplicates.** After the crash, the quality query's batch 3 was replayed and the Kafka sink wrote its 17 malformed messages again (81 on the topic for 64 malformed; later 111 for 94). Kept and explained as the at-least-once behaviour of the Kafka sink.
- **Negative lag.** On the first batch after a restart, the listener printed negative lag (latest offsets not yet fetched). The listener was fixed afterwards to report -1 (unknown); the recorded crash/recovery output still shows the old values, and the video says so. The code shown is the fixed version.
- **Health check.** The first Health run failed (ambiguous column `rows`); fixed and re-run on the same metrics file. Its "slow batches" rule flags every query because first batches took 1–3 minutes (five queries starting on two cores); the video discusses this as a poor rule.
- **Code capture.** A failed screenshot run lost the box positions; the full code capture was repeated.
- The `MemoryStream` test source (StateBench) is an internal Spark API.

## Data and sources
All data synthetic. Case study: AWS post-event summary, November 2020.
