# Chapter 11 Workbook — Reading, Writing and Managing Data

- **Video:** `Chapter_11_Reading_Writing_and_Managing_Data.mp4`
- **Code:** `code/spark-io` (run with `sbt "runMain io.<Name>"`); start with `MakeSources`
- **Versions:** Spark 4.2.1 + spark-avro, H2 2.3.232 (JDBC), Scala 2.13.18, Java 21. Scala API only.

## Learning objectives
- Formats: CSV, JSON, Parquet, ORC, Avro, text.
- Schemas: explicit schemas vs inference; malformed records; null values.
- Compression.
- JDBC: connections, reading relational databases.
- Writing DataFrames: save modes, partitioned data, partition pruning.
- The small-files problem.
- Cloud object storage fundamentals.
- Choosing a file format.

## Reader options cheat sheet
| Option | Formats | Meaning |
|---|---|---|
| `header` | CSV | first line holds the column names |
| `schema(...)` / `inferSchema` | CSV, JSON | declare types / guess them (an extra pass, can be wrong) |
| `nullValue` | CSV | text that means null, e.g. `NA` |
| `mode` | CSV, JSON | `PERMISSIVE` (default), `DROPMALFORMED`, `FAILFAST` |
| `columnNameOfCorruptRecord` | CSV, JSON | column that receives the raw text of a bad line (cache before filtering on it) |
| `mergeSchema` | Parquet | combine schemas from all files |
| `compression` | writers | `snappy`, `zstd`, `gzip`, `bzip2`, `none` |
| `partitionColumn`, `lowerBound`, `upperBound`, `numPartitions` | JDBC | parallel reads |
| `maxRecordsPerFile` | writers | cap the size of each output file |
| `spark.sql.sources.partitionOverwriteMode=dynamic` | conf | overwrite only the partitions being written |

## Real results from the course machine
The course machine has 2 cores and was shared with other jobs while these runs were made.

| Measurement | Result |
|---|---|
| `inferSchema` on the orders | `order_date` and `quantity` became strings (one bad line each) |
| PERMISSIVE / DROPMALFORMED / FAILFAST | 3,004 rows with 3 corrupt / `count()` 3,004 but 3,001 after `cache()` / job failed on `"abc"` |
| 3 M sales: CSV, JSON, Avro, Parquet, ORC | 111 / 280 / 49 / 20 / 2.7 MB; one-column sum 2.8 / 2.5 / 0.9 / 0.27 / 0.34 s |
| Parquet codecs: none, snappy, gzip, zstd | 52.1 / 20.0 / 9.3 / 3.6 MB |
| One `.csv.gz` file vs one plain CSV | 1 vs 2 partitions when read |
| Partition pruning, March 2026 | flat: 2 files, 20.1 MB, 3 M rows scanned; partitioned: 1 file, 0.7 MB, 132,856 rows |
| 2,000 small files vs 4 files | write 93 s vs 9 s; read 5.7 s vs 0.37 s |
| Ingest, two runs for the same date | identical counts; still 3,000 orders (idempotent) |

## Troubleshooting
| You see | Fix |
|---|---|
| `QUERY_ONLY_CORRUPT_RECORD_COLUMN` | `cache()` the parsed DataFrame first |
| `PATH_ALREADY_EXISTS` | choose a save mode deliberately |
| `CANNOT_MERGE_SCHEMAS` | an incompatible type change: migrate deliberately |
| `NOT_NULL_ASSERT_VIOLATION` (Datasets) | use `Option` fields (see Chapter 10) |
| JDBC `ClassNotFoundException` / `No suitable driver` | add the database's JDBC driver dependency |
| Thousands of tiny output files | `repartition` / `coalesce` before writing; compact existing data |
