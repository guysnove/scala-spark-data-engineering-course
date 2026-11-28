# Chapter 10 Workbook: RDDs, DataFrames and Datasets

- **Video:** `Chapter_10_RDDs_DataFrames_and_Datasets.mp4`
- **Code:** `code/spark-apis`, run with `sbt "runMain apis.<Name>"`, local[2]. The programs are Generate, RddBasics, PairRdds, Partitioning, Persistence, SharedVariables, DataFrames, DataFrameOps, Datasets, Conversions, NullsInDatasets, StorageTab, Catalyst and Compare (`Compare csv` / `Compare parquet`).
- **Exercises:** `code/solutions`
- **Versions:** Spark 4.2.1 · Scala 2.13.18 · Java 21. Scala API only.

## Learning objectives
- RDDs: creating them, their transformations and actions.
- Pair RDDs.
- Partitioning.
- RDD persistence.
- DataFrames: rows, columns, schemas and Spark SQL data types; DataFrame transformations and actions.
- Datasets and encoders.
- Typed vs. untyped APIs.
- RDDs vs. DataFrames vs. Datasets, and the performance implications.
- Why the optimised APIs are usually preferred.

## Note: running Spark from sbt on Java 17+
RDD shuffles with Scala lambdas need `--add-opens=java.base/java.lang.invoke=ALL-UNNAMED`. Without it the error is `InaccessibleObjectException ... SerializedLambda`. `build.sbt` adds the full list that spark-submit uses.

## Cheat sheet
| Task | RDD | DataFrame | Dataset |
|---|---|---|---|
| create | `sc.parallelize`, `sc.textFile` | `spark.read…`, `seq.toDF` | `df.as[T]`, `spark.createDataset` |
| filter | `rdd.filter(f)` | `df.filter(col("q") > 0)` | `ds.filter(_.q > 0)` or `ds.filter($"q" > 0)` |
| per key | `reduceByKey`, `aggregateByKey` | `groupBy(...).agg(...)` | `groupByKey(...).reduceGroups / mapGroups` |
| join | `join`, `cogroup` | `join(other, "key")` | `joinWith` (keeps objects) |
| convert | `rdd.toDF()` | `df.as[T]`, `df.rdd` (Rows) | `ds.toDF()`, `ds.rdd` (objects) |

## Real results from the course machine
These are from a 2-core machine shared with video rendering.

| Measurement | Result |
|---|---|
| MEMORY_ONLY vs MEMORY_ONLY_SER, 3,000,000 tuples | 446.3 MB vs 117.8 MB; second count 0.19 s vs 2.24 s |
| Cached DataFrame of the same sales, all columns | 78.7 MB (MEMORY_AND_DISK) |
| Compare on CSV, 3 runs | RDD ≈2–3 s · DataFrame ≈3.3 s · SQL ≈4.0 s · Dataset with lambdas ≈9–10 s · Dataset with columns ≈3.3 s |
| Compare on Parquet, 3 runs | RDD ≈3.2–4.7 s · DataFrame ≈1.3–2.9 s · SQL ≈1.5–1.9 s · Dataset with lambdas ≈5–7 s · Dataset with columns ≈1.4–2.2 s |
| Closure `var` vs accumulator | 0 vs 60,000 returns |
| `as[Line]` with a null Int | `NOT_NULL_ASSERT_VIOLATION`; `Option[Int]` works |

## Troubleshooting
| You see | Fix |
|---|---|
| `Task not serializable` | Your lambda captured a non-serializable object. Copy the value you need into a local `val`. |
| A `var` changed inside `foreach` stays 0 | Use an accumulator. |
| `[UNRESOLVED_COLUMN…]` AnalysisException | Fix the column name; it was checked at run time. |
| `value x is not a member of T` | A compile error in a typed Dataset lambda. Fix the field name. |
| `NOT_NULL_ASSERT_VIOLATION` | Use `Option[...]` for nullable columns in your case class. |
| A persisted RDD missing from the Storage tab | It was evicted for lack of memory. Persist less, use a serialised level, or give the executor more memory. |
