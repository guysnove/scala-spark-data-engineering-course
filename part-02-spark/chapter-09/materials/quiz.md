# Chapter 9 — Knowledge check (answers at the bottom)
1. What runs your main method? A) an executor B) the driver C) the cluster manager D) a worker
2. Which is an action? A) filter B) withColumn C) count D) groupBy
3. A job reads 6 files, filters, then reduceByKey into 6 partitions. A) 1 stage, 6 tasks B) 2 stages, 12 tasks C) 3 stages, 18 tasks D) 2 stages, 6 tasks
4. Which is a wide dependency? A) map B) filter C) reduceByKey D) withColumn
5. Why does reduceByKey usually shuffle far less than groupByKey? A) compression B) it combines values inside each partition before the shuffle C) it skips the shuffle D) it runs on the driver
6. An executor dies after writing shuffle files. Spark… A) fails the application B) recomputes only the lost map outputs from lineage, then retries C) restarts the whole job D) nothing: shuffle files are replicated
7. 2 task slots, a stage of 8 tasks × 2 s. About: A) 2 s B) 4 s C) 8 s D) 16 s
8. Where can you see the UI of a finished application? A) nowhere B) the History Server, if event logging was on C) the master UI D) the driver log only

Answers: 1 B · 2 C · 3 B · 4 C · 5 B · 6 B · 7 C · 8 B
