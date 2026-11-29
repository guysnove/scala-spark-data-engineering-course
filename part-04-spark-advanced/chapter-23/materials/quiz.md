# Chapter 23 — Knowledge check (answers at the bottom)
1. Kafka guarantees order… A) across the whole topic B) within a partition C) within a consumer group D) never
2. A topic has 3 partitions. How many consumers in one group can read in parallel? A) 1 B) 3 C) 6 D) unlimited
3. What does a consumer group commit? A) the records B) the next offset to read, per partition C) the topic's schema D) the broker's id
4. Trigger.AvailableNow() means… A) run forever B) process everything available now, in micro-batches, then stop C) one record at a time D) only new data from now on
5. In append mode, when is a window written? A) immediately B) when the watermark passes its end C) every batch D) never
6. The quarantine query crashed with offsets/5 written but no commits/5. On restart, Spark… A) skips batch 5 B) re-runs batch 5 with the same offsets C) starts from the beginning D) fails
7. Why were there no duplicates after the re-run? A) luck B) replayable source + checkpoint + the file sink's metadata log C) Kafka deleted them D) the listener
8. A streaming query's state keeps growing. First suspect? A) too many partitions B) a missing or too long watermark C) the trigger D) Kafka retention

**Answers:** 1 B · 2 B · 3 B · 4 B · 5 B · 6 B · 7 B · 8 B
