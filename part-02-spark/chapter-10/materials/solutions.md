# Chapter 10 — Solutions
These are real runs from 28 Nov 2026: local[2], Spark 4.2.1, Java 21. The logs are in `verification/solutions_run.log`.

## Guided 1–3: `TopProducts.scala`
```
RDD:       (P005,60000), (P010,60000), (P015,60000)
DataFrame: (P005,60000), (P010,60000), (P015,60000)
Dataset:   ProductTotal(P005,60000), ProductTotal(P010,60000), ProductTotal(P015,60000)
```
- All three give the same answer. The tie comes from the regular synthetic data, so ordering by product name breaks it.
- In the DataFrame plan, `orderBy + limit` becomes `TakeOrderedAndProject`.
- The scan reads only `product, quantity`.

## Guided 4: `CacheDataFrame.scala`
```
not cached: revenue by store       12.53 s
not cached: lines by product        4.09 s
cache(): first action fills it     17.83 s
cached: revenue by store            1.77 s
cached: lines by product            2.65 s
storage level: Disk Memory Deserialized 1x Replicated
```
A DataFrame's `cache()` uses MEMORY_AND_DISK. For an RDD, `cache()` means MEMORY_ONLY.

## Independent A: `MonthPartitioner.scala`
- The months fall into partitions 1–11, with about 251,000–278,000 sales each.
- Partition 12 is empty, because the generated dates run from 1 Jan to 30 Nov 2026.
- `every record is in its month's partition: true`

## Independent B: `Pushdown.scala` (Parquet)
```
lambda: PushedFilters: [], ReadSchema: struct<id:string,date:date,store:string,product:string,quantity:int,price:double>
column: PushedFilters: [IsNotNull(store), EqualTo(store,ST07)], ReadSchema: struct<store:string,price:double>
lambda: 75,000 rows in 2.17 s
column: 75,000 rows in 0.87 s
```

## Independent C: `Schemas.scala`
```
no schema        jobs: 1   6.79 s  all columns string
inferSchema      jobs: 2  12.16 s  date:date, quantity:int, price:double
explicit schema  jobs: 0   0.77 s  date:date, quantity:int, price:double
```
- With no schema, Spark still runs one job, to read the header line.
- `inferSchema` reads the data to guess the types.
- An explicit schema is free, and the result is exactly the types you chose.
