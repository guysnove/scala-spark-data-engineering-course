# spark-apis (Chapter 10)

Run `sbt "runMain apis.Generate"` first. It writes 3,000,000 sales as CSV (`data/sales`) and as Parquet (`data/sales_parquet`), plus 40 stores. Then run `sbt "runMain apis.<Name>"`:

| Name | Topic |
|---|---|
| RddBasics | creating RDDs, transformations, actions |
| PairRdds | reduceByKey, aggregateByKey, join, cogroup |
| Partitioning | HashPartitioner, custom partitioner, repartition / coalesce |
| Persistence | storage levels, measured |
| StorageTab | persisted data in the Spark UI (holds 60 s; pass a number of seconds) |
| SharedVariables | closures, accumulators, broadcast variables, serialisation |
| DataFrames, DataFrameOps | schemas, Rows, columns, data types, everyday transformations |
| Datasets, Conversions, NullsInDatasets | typed Datasets, encoders, converting between APIs, Option for nulls |
| Catalyst | parsed vs optimised vs physical plans |
| Compare csv / Compare parquet | the practical project: five APIs, timed; plans in `out/plans/` |
