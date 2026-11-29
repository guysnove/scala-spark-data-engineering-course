# Chapter 13 Workbook — Spark SQL, Delta Lake and Lakehouse Foundations

- **Video:** `Chapter_13_Spark_SQL_Delta_Lake_and_Lakehouse_Foundations.mp4`
- **Code:** `code/spark-lakehouse` (run with `sbt "runMain lake.<Name>"`). Start with `MakeShop`; the project is `ReportingPipeline`.
- **Versions:** Spark 4.2.1 + spark-hive (a local metastore) + Delta Lake 4.4.1 (`delta-spark_2.13`), Scala 2.13.18, Java 21. Scala API and Spark SQL only.
- **Data:** a synthetic online shop made by `MakeShop`. No real people or companies.

## Learning objectives
- SQL: SELECT, WHERE, ORDER BY, joins, aggregations, ROLLUP, PIVOT.
- Subqueries and CTEs, including recursive ones.
- Advanced functions: FILTER, QUALIFY, the `|>` pipe syntax, parameters.
- Window functions in SQL.
- Temporary views, and Spark SQL vs the DataFrame API.
- Physical plans.
- Data lakes, data warehouses and the lakehouse.
- Delta Lake:
  - the transaction log;
  - ACID transactions;
  - schema enforcement and evolution;
  - MERGE, UPDATE and DELETE;
  - history and time travel;
  - maintenance;
  - open table formats.

## Setting up Delta Lake in a Scala project
```scala
libraryDependencies += "io.delta" %% "delta-spark" % "4.4.1"     // built for Spark 4.2
SparkSession.builder()
  .config("spark.sql.extensions", "io.delta.sql.DeltaSparkSessionExtension")
  .config("spark.sql.catalog.spark_catalog", "org.apache.spark.sql.delta.catalog.DeltaCatalog")
```

## Delta cheat sheet
| Task | SQL |
|---|---|
| Create from a query | `CREATE TABLE t USING DELTA AS SELECT …` |
| Upsert | `MERGE INTO t USING s ON … WHEN MATCHED [AND cond] THEN UPDATE SET … WHEN NOT MATCHED THEN INSERT …` |
| Delete rows matching another table | `MERGE INTO t USING s ON … WHEN MATCHED THEN DELETE` (Delta's DELETE does not accept subqueries) |
| Allow a new column | `.option("mergeSchema", "true")`, or `MERGE WITH SCHEMA EVOLUTION INTO …` |
| Rules | `ALTER TABLE t ADD CONSTRAINT c CHECK (…)`; declare `NOT NULL` at `CREATE TABLE` |
| History / the past | `DESCRIBE HISTORY t`; `… FROM t VERSION AS OF 3`; `… TIMESTAMP AS OF '…'` |
| Undo | `RESTORE TABLE t TO VERSION AS OF 3` |
| Idempotent daily overwrite | `.mode("overwrite").option("replaceWhere", "ingest_date = DATE'…'")` |
| Label commits | `spark.databricks.delta.commitInfo.userMetadata` |
| Maintenance | `OPTIMIZE t [ZORDER BY (c)]`; `VACUUM t` (7-day default retention) |

## Real results from the course machine
The course machine has 2 cores and was shared with video rendering while these runs were made, so timings vary.

| Measurement | Result |
|---|---|
| SQL vs DataFrame, the same query | optimized plans identical; the same answer |
| `aggregate(…, 0D, …)` over money | 861.4100000000001: use decimals for money |
| Parameter with a hostile value | 0 matches; the table was unharmed |
| Delta table after INSERT + DELETE | 44,063 rows; the same folder read as plain Parquet: 90,374 |
| Overwrite that fails part way | Parquet: folder unreadable (old data gone). Delta: 1,000,000 rows, still version 0 |
| Two concurrent writers | one committed, the other `ConcurrentAppendException` (which one varies between runs) |
| UPDATE 77,379 rows (copy-on-write) | 922,621 unchanged rows copied |
| DELETE with deletion vectors | 6,310 deleted, 0 copied, 2 deletion vectors |
| 30 small appends | 60 files; checkpoints at versions 10 and 20 |
| ZORDER BY customer_id | query read 1 of 14 files (2.6 MB of 35.7 MB) |
| VACUUM RETAIN 0 HOURS | refused by default; after disabling the check: 61 files deleted, time travel to v5 fails |
| Pipeline, 3 days | 1,000,000 → 1,020,000 → 1,040,000 → 1,060,000 orders; 500 duplicates removed; 200 late events ignored; 3 customers erased, 172 orders unlinked |
| Re-run of day 3 | 0 inserted, 0 updated, no new commit (idempotent) |

## Troubleshooting
| You see | Fix |
|---|---|
| `DELTA_METADATA_MISMATCH` on write | a schema change: fix the data, or evolve on purpose (`mergeSchema`) |
| `DELTA_UNSUPPORTED_SUBQUERY` in DELETE/UPDATE | use `MERGE … WHEN MATCHED THEN DELETE / UPDATE` |
| `ConcurrentAppendException` | two writers changed the same files: retry, or have one writer per table |
| `DELTA_VACUUM_RETENTION_PERIOD_TOO_SHORT` | keep at least 7 days. Only disable the check if you are sure no reader needs the old files. |
| `TABLE_OR_VIEW_NOT_FOUND` for `` delta.`path` `` | path-based access needs an absolute path; or use catalog names |
| `UNBOUND_SQL_PARAMETER` with the Delta extension | seen with Spark 4.2.1 + Delta 4.4.1: run parameterized SQL in a session without the extension, or test newer versions |
| Derby "another instance … booted" | the local metastore allows one session at a time: run programs one by one |
