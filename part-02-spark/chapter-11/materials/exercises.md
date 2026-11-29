# Chapter 11 — Exercises

Work in `code/spark-io`. First run `sbt "runMain io.MakeSources"`, which creates `sources/` and `data/sales`. Solutions are in `code/solutions` (run `sbt "runMain solutions.<Name>"`) and in `solutions.md`.

## Guided 1 — Nested JSON (done together: `io.ReadJson`)
Read `sources/customers`, then:
- select `address.city` and `size(tags)`;
- `explode(tags)` and count customers per tag;
- count customers per city;
- count customers with a null email.

## Guided 2 — Partition pruning (done together: `io.Partitioned`)
Write the sales twice, flat and with `partitionBy("year", "month")`. Then filter March 2026 in both copies and compare:
- the `PartitionFilters`;
- the files read;
- the bytes read;
- the rows the scan outputs.

## Guided 3 — Save modes (done together: `io.SaveModes`)
Write a small DataFrame to a folder that already exists, using each save mode in turn:
- the default (`errorifexists`);
- `append`, twice;
- `ignore`;
- `overwrite`.

Explain each result. Which mode is idempotent?

## Guided 4 — From a database to the lake
1. Read the H2 `products` table with a partitioned JDBC read (column `id`, from 1 to 250, 4 partitions).
2. Write it to `out/lake/products` with `partitionBy("CATEGORY")`.
3. Count the files in each category folder, and explain the number.

## Independent A — Missing emails
Read the customers with a declared schema, including `_corrupt_record`. Then:
- write customers with a null or blank email to `out/no_email` as JSON, with `_reason`;
- write the rest to `out/customers_ok` as Parquet;
- print the counts: read, unreadable, missing email, ok.

## Independent B — Codecs for JSON
Write `data/sales` as one JSON file three times: with no compression, gzip and bzip2. For each, compare the size and the number of partitions Spark uses to read it back.

## Independent C — One file per partition
`repartition(6)` the sales, then write them partitioned by year and month two ways:
- directly;
- after `repartition(col("year"), col("month"))`.

Count the files in each output, and explain the difference.
