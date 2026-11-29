# spark-lakehouse (Chapter 13)

Run `sbt "runMain lake.MakeShop"` first. It creates the synthetic data:
- `data/history/`: customers, products, orders and order_lines, as Parquet;
- `data/changes/`: three days of order changes, as JSON.

No real people or companies appear in it.

Tables are created in `spark-warehouse/`, with a local Hive metastore in `metastore_db/`. Run one program at a time: the local metastore allows only one Spark session.

| Name | Topic |
|---|---|
| SqlBasics | temporary views, SELECT, WHERE, ORDER BY, expressions, NULL |
| SqlJoins | joins, GROUP BY, HAVING, ROLLUP, PIVOT |
| SqlSubqueries | scalar / IN / EXISTS / correlated subqueries, CTEs, a recursive CTE |
| SqlFunctions | CASE, dates, strings, array lambdas, FILTER, QUALIFY, `\|>` pipe syntax, parameters |
| SqlWindows | rank, running totals, LAG, share of total, NTILE, named windows |
| SqlVsDataFrame | same plan from SQL and DataFrames; EXPLAIN FORMATTED |
| DeltaFirstTable | a Delta table's files and `_delta_log` commits |
| DeltaAcid | a failed overwrite: Parquet vs Delta; two concurrent writers |
| DeltaSchema | schema enforcement, mergeSchema, CHECK and NOT NULL constraints |
| DeltaDml | UPDATE, DELETE, MERGE with metrics; deletion vectors |
| DeltaHistory | DESCRIBE HISTORY, VERSION / TIMESTAMP AS OF, RESTORE |
| DeltaMaintenance | small files, checkpoints, OPTIMIZE, ZORDER, VACUUM |
| ReportingPipeline | **the practical project**: `init`, then `run 2026-11-01` (… `-02`, `-03`), then `report` |

The SQL programs use `Common.session(name, delta = false)`. On the course machine, Spark 4.2.1 with Delta 4.4.1's SQL extension switched on left SQL parameters (`:name`) unbound.
