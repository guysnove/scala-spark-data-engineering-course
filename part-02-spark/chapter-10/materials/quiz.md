# Chapter 10 — Knowledge check (answers at the bottom)
1. Which RDD operation is an action? A) map B) filter C) reduce D) flatMap
2. After partitionBy(new HashPartitioner(4)), reduceByKey on the result… A) shuffles again B) uses the existing partitions C) fails D) runs on the driver
3. coalesce(12) on an RDD with 6 partitions gives… A) 12 B) 6 C) an error D) 1
4. rdd.cache() means: A) DISK_ONLY B) MEMORY_ONLY C) MEMORY_AND_DISK_2 D) nothing until unpersist
5. A misspelt column name in a DataFrame select is found… A) by the compiler B) at run time, during analysis C) never D) by the cluster manager
6. An Encoder… A) compresses files B) converts between JVM objects and Spark's binary rows C) encrypts data D) chooses partitions
7. Why was the typed Dataset with lambdas slowest? A) more shuffle B) per-row object conversion and no optimisation inside lambdas C) Python D) no partitions
8. Which plan line shows Spark reading only some columns? A) Exchange B) ReadSchema: struct<store,quantity,price> C) HashAggregate D) BroadcastExchange

Answers: 1 C · 2 B · 3 B · 4 B · 5 B · 6 B · 7 B · 8 B
