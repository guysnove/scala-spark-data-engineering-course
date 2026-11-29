# Chapter 11 — Knowledge check (answers at the bottom)
1. Which reader mode keeps every line and lets you capture the raw text of bad ones? A) FAILFAST B) PERMISSIVE C) DROPMALFORMED D) ERRORIFEXISTS
2. Why did DROPMALFORMED's count() still return 3,004? A) a bug in the CSV B) count() needs no columns, so they were never parsed C) it's the default D) the cache was full
3. A query sums one column of a wide table. Which format reads the least? A) CSV B) JSON C) Avro D) Parquet
4. A single 50 GB file.csv.gz is read with… A) ~400 tasks B) 1 task C) one task per core D) it can't be read
5. Which save mode can create duplicates when a job is retried? A) overwrite B) append C) ignore D) errorifexists
6. Partition pruning skips… A) unneeded columns B) folders whose partition values can't match C) duplicates D) corrupt records
7. A good partition column usually has… A) millions of values B) a modest number of values that queries filter on C) only nulls D) unique ids
8. A database password should come from… A) the Scala code B) configuration or a secret store C) the README D) build.sbt

Answers: 1 B · 2 B · 3 D · 4 B · 5 B · 6 B · 7 B · 8 B
