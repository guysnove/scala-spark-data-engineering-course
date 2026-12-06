# Chapter 30 Quiz (answers at the end)
1. The same file was sent twice under two names. How did the platform know? (a) by the file name (b) by the SHA-256 of its bytes (c) by its size (d) it didn't
2. Why does a file cut off in transfer fail before any row is loaded? (a) validation reads the whole file before loading (b) Spark refuses gzip (c) the monitor stops it (d) bronze rejects it
3. Where is version 1 of an updated claim kept? (a) nowhere: it's overwritten (b) in silver.claims (c) in silver.claims_history (d) in gold
4. How is a claim priced by plan when the member changed plan? (a) by the current plan (b) by the first plan (c) it's left out (d) by the plan valid on the service date (SCD2, point in time)
5. Run A's first failure was AZURE_QUOTA_EXCEEDED. What was it? (a) a code bug (b) bad data (c) a capacity limit: 4 cores, already used by QA's deployment (d) a missing file
6. Why did listing files work locally but fail on Databricks? (a) the Hadoop FileSystem API gets no Unity Catalog credentials; Spark's readers do (b) the files were missing (c) a firewall (d) a typo
7. How do we know the full reprocessing was correct? (a) the job succeeded (b) someone looked (c) it's idempotent (d) it compared counts and totals before and after, and fails if they differ
8. Which change made the biggest difference in the experiments? (a) broadcast join (b) built-in expressions (c) 8 shuffle partitions instead of 200 (d) AQE skew join

**Answers:** 1 b · 2 a · 3 c · 4 d · 5 c · 6 a · 7 d · 8 c
