# Chapter 11 — Solutions

These are real runs from 28 Nov 2026 (local[2]). The full logs are in `verification/`.

## Guided 1–3 (done together)
See the video and `verification/chapter_runs.log`, sections `readjson`, `partitioned` and `savemodes`.

## Guided 4 — `JdbcToLake.scala`
```
read 250 products in 4 partitions
CATEGORY=Books     4 file(s), 50 rows
...
CATEGORY=Toys      4 file(s), 50 rows
```
There are 4 files per category because each of the 4 read partitions (tasks) wrote its own file into every category folder it had rows for. To get one file per category, `repartition(col("CATEGORY"))` before writing, as in Independent C.

## Independent A — `EmailCheck.scala`
```
read 301, unreadable 1, missing email 12, ok 288
```

## Independent B — `JsonCodecs.scala`
```
codec          size  partitions when read
none       279.8 MB  3
gzip        35.7 MB  1
bzip2       13.3 MB  2
```
- gzip can't be split, so the whole file is read by one task.
- bzip2 is splittable and smallest, but the slowest to compress and decompress.

## Independent C — `OneFilePerPartition.scala`
```
out/by-month-plain            144 files in 24 month folders
out/by-month-repartitioned     24 files in 24 month folders
```
Without repartitioning, each of the 6 tasks writes one file into every month folder it has rows for: 6 × 24 = 144 files. Repartitioning by `(year, month)` sends each month to one task.
