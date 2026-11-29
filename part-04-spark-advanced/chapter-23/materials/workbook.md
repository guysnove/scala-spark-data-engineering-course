# Chapter 23 Workbook — Kafka and Spark Structured Streaming

- **Video:** `Chapter_23_Kafka_and_Spark_Structured_Streaming.mp4`
- **Code:** `code/kafka` (a single-node Kafka 4.4.0 broker in KRaft mode, from Maven artifacts, plus scripts); `code/streaming` (package `stream`: producer, consumers, Structured Streaming programs, the pipeline); `code/solutions`.
- **Versions:** Apache Kafka 4.4.0 broker; kafka-clients 3.9.2 (the version Spark 4.2.1 is built with); Spark 4.2.1 Scala API with spark-sql-kafka-0-10; Scala 2.13.18; Java 21. No PySpark.
- **Data:** synthetic card transactions (no real people), with planted problems and late events.

## Setup
```
cd code/kafka && bin/start-kafka.sh
bin/kafka.sh topics --create --topic transactions --partitions 3 --replication-factor 1
cd ../streaming
sbt "runMain stream.Producer 5000 1 2026-11-29T10:00:00Z"
```
Stop the broker with `code/kafka/bin/stop-kafka.sh`.

## Walkthrough
| Step | Command | Our result |
|---|---|---|
| Produce | `stream.Producer 5000 1 …` | 1,540 / 1,752 / 1,708 per partition |
| Console consumer | `bin/kafka.sh console-consumer --topic transactions --from-beginning --max-messages 3 …` | partition 0, offsets 0–2 |
| Consumer group | `stream.Consumers fraud-checks 1000`; `bin/kafka.sh consumer-groups --describe --group fraud-checks` | partitions split 2 + 1; lag per partition |
| First stream | `stream.FirstStream` | 6 micro-batches (≤1,000 each), offsets per batch |
| Output modes | `stream.Modes` | append / update / complete per batch; complete counts a very late event |
| Pipeline | `stream.Pipeline available-now`; `stream.Verify` | 5,000 = 4,885 valid + 115 quarantined |
| Crash | `stream.Pipeline crash 2` | quarantine: offsets/5 without commits/5 |
| Recover | `stream.Pipeline available-now`; `stream.Verify` | 10,000 = 9,810 + 190; 0 duplicates |
| Live | `stream.Pipeline run 110` + `stream.Producer 3000 4 … 50` | steady 250 rows per 5-second batch |

## Questions
1. Why key events by account?
2. Why does `Verify` show only a few closed windows after the first run?
3. What exactly did Spark redo after the crash, and how did it know?
4. Why does Spark's query not appear as a Kafka consumer group with offsets?
5. Which output mode would you use for a dashboard table that is overwritten? For files?
