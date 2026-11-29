# Chapter 24 Workbook — Advanced Streaming, Stateful Processing, and Reliability (Major Project 3)

- **Video:** `Chapter_24_Advanced_Streaming_Stateful_Processing_and_Reliability.mp4`
- **Code:** `code/kafka` (single-node Kafka 4.4.0, as in Chapter 23); `code/monitoring` (package `mon`); `code/solutions`.
- **Versions:** Kafka 4.4.0 broker; kafka-clients 3.9.2; Spark 4.2.1 Scala API; Delta Lake 4.4.1; Scala 2.13.18; Java 21. No PySpark.
- **Data:** synthetic transactions with planted duplicates, poison messages, late events, bursts, spikes and card blocks. No real cards or people.

## Setup
```
cd code/kafka && bin/start-kafka.sh
for t in transactions card_blocks transactions_dlq; do bin/kafka.sh topics --create --topic $t --partitions 3 --replication-factor 1; done
cd ../monitoring
sbt "runMain mon.MakeAccounts"
sbt "runMain mon.Gen 6000 1 2026-11-29T10:00:00Z"
sbt "runMain mon.Monitor available-now"
sbt "runMain mon.Verify"
```

## The five queries
| Query | Kind | Sink |
|---|---|---|
| quality | stateless | dead-letter topic + `lake/quality` (MERGE by batch id) |
| transactions | dedupe (watermark) + stream-static join | `lake/transactions` (Delta, exactly-once) |
| rules | flatMapGroupsWithState (burst, spike), event-time timeouts | `lake/alerts` (MERGE) + notifier |
| blocked | stream-stream join with card blocks (30-minute range) | `lake/alerts` (MERGE) + notifier |
| spend | 5-minute windows, append | `lake/spend` (Delta) |

## Our results
| Run | Result |
|---|---|
| First run | 6,155 messages → 5,989 transactions (136 duplicates, 30 dead letters); 30 alerts (3 burst, 9 spike, 18 blocked card); MERGE conflicts retried |
| Crash in rules batch 3 | offsets 0–3, commits 0–2; replay: 0 new deliveries, 5 duplicates ignored |
| After recovery | 11,973 transactions, all unique; 61 alerts; dead-letter topic 81 for 64 malformed (Kafka sink at-least-once) |
| Supervised failure in batch 6 | restart after 4 s; 0 new deliveries, 8 duplicates ignored; 17,963 transactions; 90 alerts |
| State store | 600,000 keys: HDFS-backed 213 MB reported, heap 719 MB; RocksDB heap 292 MB |
| Throughput | limit 1,000: 19 batches, 18.1 s; limit 20,000: 1 batch, 9.6 s |

## Questions
1. Which queries hold state, and what bounds each one?
2. Why did the dead-letter topic receive duplicates, but the alerts table didn't?
3. What would break if alert ids were random UUIDs?
4. Why did the health check flag every query, and how would you fix the rule?
