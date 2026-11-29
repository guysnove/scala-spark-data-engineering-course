# spark-transform (Chapter 12)

Run `sbt "runMain claims.MakeClaims"` first. It creates `data/`:
- system A claims as CSV (text amounts, mixed-case status);
- system B claims as JSON (other names, US dates);
- members and providers.

All of this data is synthetic.

Then run each program with `sbt "runMain claims.<Name>"`, and the unit tests with `sbt test`:

| Name | Topic |
|---|---|
| ColumnFunctions | strings, dates, timestamps; try_cast vs cast (ANSI); when / coalesce / CASE |
| NestedData | arrays, higher-order functions, explode, structs, collect_list, JSON columns |
| NullsAndDuplicates | coalesce / nvl / nullif; nulls in sort and group; distinct vs dropDuplicates vs window |
| Aggregations | groupBy with many aggregates, rollup, pivot, approx_count_distinct |
| Joins | six join types, duplicate and null key traps, broadcast, anti/semi on real data |
| Eligibility | equality + date-range join; range-only join (nested loop) |
| Windows | row_number, rank, dense_rank, lag, lead, running totals, latest record |
| RollingWindows | rowsBetween vs rangeBetween |
| Udfs | UDF vs built-in: results, timing, plans |
| Transforms | reusable `DataFrame => DataFrame` functions (tested in `src/test`) |
| ClaimsPipeline | **the practical project**: two systems → standardise → dedup → validate → latest valid → enrich → Parquet by month |
