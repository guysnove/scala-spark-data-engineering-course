# Chapter 24 — References

## Spark Structured Streaming (Scala API)
- Programming guide (stateful operations, watermarks, joins, deduplication, fault tolerance): https://spark.apache.org/docs/latest/streaming/index.html
- Arbitrary stateful operations (flatMapGroupsWithState, transformWithState): see the programming guide's "Arbitrary Stateful Operations"
- State store (RocksDB provider) and performance tips: see the programming guide's "State Store" section
- Kafka integration (maxOffsetsPerTrigger, minOffsetsPerTrigger, maxTriggerDelay): https://spark.apache.org/docs/latest/streaming/structured-streaming-kafka-integration.html

## Delta Lake
- Table streaming reads and writes (exactly-once with txnAppId/txnVersion): https://docs.delta.io/latest/delta-streaming.html
- Concurrency control (optimistic concurrency, ConcurrentAppendException): https://docs.delta.io/latest/concurrency-control.html
- MERGE: https://docs.delta.io/latest/delta-update.html

## Case study
- AWS, "Summary of the Amazon Kinesis Event in the Northern Virginia (US-EAST-1) Region" (November 2020): https://aws.amazon.com/message/11201/
