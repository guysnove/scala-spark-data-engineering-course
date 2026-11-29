# Chapter 22 — Knowledge check (answers at the bottom)
1. Which plan first knows the type of every column? A) the parsed plan B) the analyzed plan C) the physical plan D) none
2. 1 + 1 = 2 in a WHERE clause disappeared from the optimized plan. Which rules did that? A) predicate pushdown B) constant folding and boolean simplification C) column pruning D) AQE
3. Pushdown read 13,966 rows instead of 3,000,000. What made that possible? A) a broadcast B) the file was sorted by date, so row-group min/max could skip data C) caching D) more partitions
4. Before ANALYZE TABLE, Spark estimated a filtered table at its full file size. What does CBO need? A) more memory B) statistics: row counts, column min/max, distinct counts C) a broadcast hint D) AQE
5. AQE turned a sort-merge join into a broadcast hash join. When did it decide? A) at parse time B) after a shuffle stage ran and it saw the real size C) when the table was saved D) never
6. The same 3M rows: 109 MB as a cached DataFrame, 800 MB as an RDD of objects. Why? A) DataFrames drop columns B) objects carry headers and separate strings; DataFrames store compact columnar bytes C) the RDD was duplicated D) Kryo
7. What does checkpoint() do that cache() doesn't? A) stores data in memory B) cuts the lineage: the plan restarts from the saved data C) speeds up joins D) compresses data
8. collect() of 3M rows failed with OutOfMemoryError. The best fix for a big result? A) a bigger driver B) write it out from the executors, or aggregate first C) more partitions D) Kryo

**Answers:** 1 B · 2 B · 3 B · 4 B · 5 B · 6 B · 7 B · 8 B
