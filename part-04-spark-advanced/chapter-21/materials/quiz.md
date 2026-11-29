# Chapter 21 — Knowledge check (answers at the bottom)
1. A stage has 12 tasks and the machine has 2 cores. How do they run? A) all 12 at once B) in waves: 2 at a time C) one after another on one core D) Spark refuses to run
2. Which of these causes a shuffle? A) filter B) withColumn C) groupBy D) select
3. Why did groupBy + sum shuffle 0.5 MB, but groupBy + collect_list 13 MB? A) sum is a faster function B) partial aggregation: sums combine on the map side; a list keeps every value C) collect_list disables the shuffle D) different shuffle partitions
4. You need fewer output files after a big filter. Which is cheaper? A) repartition(n) B) coalesce(n) C) orderBy D) cache
5. In the Spark UI, which pattern signals skew? A) all tasks equally slow B) max records far above the median, quartiles close together C) many skipped stages D) zero shuffle
6. Why did the broadcast join have no skew? A) it used more memory B) the big side wasn't shuffled, so no partition gathered the hot key C) AQE split it D) it sorted the data
7. With spark.memory.fraction = 0.05, what happened to the 1-partition sort? A) it failed with out of memory B) it spilled ~90 MB to disk and finished C) it used the network D) nothing
8. Filtering on service_month read 1 file instead of 12. Why? A) Parquet compression B) partition pruning: the data was partitioned by service_month C) caching D) a broadcast

**Answers:** 1 B · 2 C · 3 B · 4 B · 5 B · 6 B · 7 B · 8 B
