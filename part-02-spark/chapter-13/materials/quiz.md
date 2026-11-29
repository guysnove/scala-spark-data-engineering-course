# Chapter 13 — Knowledge check (answers at the bottom)
1. Which clause filters groups after aggregation? A) WHERE B) HAVING C) QUALIFY D) ORDER BY
2. A Spark SQL query and the equivalent DataFrame code… A) SQL is always faster B) DataFrames are always faster C) go through the same optimizer and usually get the same plan D) can't be mixed
3. What makes a folder of Parquet files a Delta table? A) a special Parquet version B) the `_delta_log` transaction log C) a database server D) file names
4. A Delta overwrite fails half way. Readers then see… A) an empty table B) half old and half new data C) the previous version, unchanged D) an error until repaired
5. You append a DataFrame with an extra column to a Delta table. By default… A) the column is dropped silently B) the write is rejected (schema enforcement) C) the table is rewritten D) the column is renamed
6. Upserting a day of changes into a Delta table is done with… A) INSERT OVERWRITE B) MERGE INTO … WHEN MATCHED … WHEN NOT MATCHED C) UNION D) a full rebuild every time
7. After DELETE, old rows are still readable with VERSION AS OF until… A) the next query B) OPTIMIZE runs C) VACUUM removes the old files (after the retention period) D) never: they're gone at once
8. `OPTIMIZE … ZORDER BY (customer_id)` helps because… A) it adds an index server B) it compacts files and clusters rows so min/max statistics can skip files C) it caches the table D) it partitions by customer_id

Answers: 1 B · 2 C · 3 B · 4 C · 5 B · 6 B · 7 C · 8 B
