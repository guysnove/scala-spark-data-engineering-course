# spark-fundamentals (Chapter 8)

1. `sbt "runMain fundamentals.Generate"` — write 6,000,000 synthetic transactions to `data/transactions/` (8 part files, ~260 MB).
2. `sbt "runMain fundamentals.SingleMachine stream"` — plain Scala, one thread, streaming.
   `sbt "runMain fundamentals.SingleMachine load-all"` — plain Scala, everything in memory (fails with OutOfMemoryError at -Xmx1536m).
3. `sbt "runMain fundamentals.Distributed local[1]"` and `"... local[2]"` — Spark with 1 or 2 parallel task slots. Add a second argument (seconds) to keep the Spark UI open at http://localhost:4040.
4. `sbt "runMain fundamentals.Partitions"` — partitions, tasks and lineage.
5. `sbt "runMain fundamentals.FaultTolerance"` — a failed task is retried and the job still succeeds.
