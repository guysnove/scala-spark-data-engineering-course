# Chapter 10 — Exercises

Work in `code/spark-apis`. Generate the data first with `sbt "runMain apis.Generate"`; it writes CSV and Parquet to `data/`. Solutions are in `code/solutions` (run `sbt "runMain solutions.<Name>"` there) and in `solutions.md`.

## Guided 1 — Top products with a pair RDD (done together)
Find the 3 products with the most units sold, ignoring returns (quantity ≤ 0):
- read `data/sales` as text;
- map to `(product, quantity)`;
- `reduceByKey`;
- `takeOrdered(3)` by quantity, descending, then by name.

## Guided 2 — The same with a DataFrame (done together)
Use `groupBy("product").agg(sum("quantity"))`, `orderBy(desc(...), col("product"))` and `limit(3)`. Call `explain()`: which operator replaced the sort plus limit?

## Guided 3 — The same with a Dataset (done together)
Use `as[Sale]`, `groupByKey(_.product)` and `mapGroups`, returning a `ProductTotal(product, quantity)` case class.

## Guided 4 — Cache a DataFrame
Filter the sales (quantity > 0) and add a revenue column. Then run two queries on the result (revenue by store, lines by product):
1. Time them.
2. `cache()` and `count()`, then time the two queries again.
3. Print `storageLevel`. Which level does a DataFrame's `cache()` use?

## Independent A — A month partitioner
Write a `Partitioner` with 12 partitions that sends each sale (key: its date string) to the partition for its month. Print the number of sales per partition. Check that every record is in its own month's partition.

## Independent B — Lambda or column?
On `data/sales_parquet` as a `Dataset[Sale]`, select the prices of store ST07 in two ways:
- `filter(s => s.store == "ST07").map(_.price)`
- `filter($"store" === "ST07").select($"price".as[Double])`

For each, compare `PushedFilters` and `ReadSchema` in the executed plan, and the time.

## Independent C — Three ways to a schema
Read the CSV three ways:
- with no schema;
- with `inferSchema`;
- with an explicit schema.

For each, count the jobs (use a listener), the time and the resulting column types.
