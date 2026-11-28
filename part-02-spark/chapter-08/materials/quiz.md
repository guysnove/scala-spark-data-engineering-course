# Chapter 8 — Knowledge check (answers at the bottom)
1. Reading 1 TB from one disk at 500 MB/s takes roughly: A) 3 s B) 33 minutes C) 3 days D) 33 hours
2. In Spark, what runs tasks? A) the driver only B) executors C) the NameNode D) the cluster manager
3. Scaling out means: A) a bigger machine B) more machines C) compression D) more threads on one core
4. "Move the computation to the data" is: A) shuffling B) data locality C) replication D) caching
5. A shuffle is expensive because: A) GPU B) data is written, sent over the network and deserialised C) deletes data D) runs on the driver
6. Spark recovers a lost partition by: A) a backup of every intermediate result B) re-running its lineage elsewhere C) it can't D) the driver's memory
7. HDFS stores each block by default: A) once B) on 3 DataNodes C) only on the NameNode D) in memory only
8. Our 258 MB test was faster in plain Scala because: A) Spark is always slower B) Spark's fixed overheads dominate on small data and 2 busy cores C) corrupt CSV D) Scala can't use Spark

Answers: 1 B · 2 B · 3 B · 4 B · 5 B · 6 B · 7 B · 8 B
