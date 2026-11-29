# Chapter 24 — Knowledge check (answers at the bottom)
1. Which operation is stateful? A) filter B) from_json C) dropDuplicatesWithinWatermark D) select
2. How does flatMapGroupsWithState keep per-key state bounded? A) it can't B) timeouts: remove state for keys with no activity C) more memory D) checkpoints
3. A stream-stream join needs… A) nothing special B) watermarks on both sides and a time-range condition C) a broadcast D) complete mode
4. Which sink is at-least-once? A) Delta B) file (Parquet) C) Kafka D) none
5. After the crash, rules batch 3 ran again. Why no duplicate alerts? A) Spark skipped it B) deterministic alert ids + MERGE + an idempotency key at the notifier C) luck D) the retry helper
6. Two queries MERGE into one Delta table at the same time. What happened? A) data corruption B) one got a ConcurrentAppendException; a retry with backoff succeeded C) both blocked forever D) nothing
7. maxOffsetsPerTrigger is… A) automatic backpressure B) a cap on each micro-batch's size C) a Kafka setting D) a watermark
8. Why RocksDB for large state? A) it's always faster B) state lives off the JVM heap: stable memory, less GC C) it needs no checkpoint D) it removes the watermark

**Answers:** 1 C · 2 B · 3 B · 4 C · 5 B · 6 B · 7 B · 8 B
