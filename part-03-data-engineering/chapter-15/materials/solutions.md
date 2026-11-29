# Chapter 15 — Solutions

These are real runs from 29 Nov 2026. The full logs are in `verification/`.

## Guided 1–3 (done together)
See the video and `verification/chapter_runs.log`, sections `apidemo`, `apilog`, `p_*` and `arrival*`.

## Guided 4 — `ReturnsSource.scala`
```
returns    read     301  written     300  rejected    1
returns    read       0  written       0  rejected    0   no new files
```
The new source is about 20 lines. Audit, quarantine and the file manifest come from the framework.

## Independent A — `DetectDeletes.scala`
```
keys in source: 2020, distinct keys in bronze: 2030, deleted at source: 10   (C1991 … C2000)
num_inserted_rows 10
```
Reading only the keys is cheap compared with a full extract.

## Independent B — `WatermarkEdge.scala`
```
current watermark for customers: 2026-11-06 11:00:00
updated_at >  watermark: 0 rows (C9999 missed)
updated_at >= watermark: 31 rows, of which 1 not already in bronze: C9999
```

## Independent C — `ParallelJdbc.scala`
```
1 connection   (1 partition)   2.28 s
4 connections  (4 partitions)  0.71 s
1 connection   (1 partition)   0.64 s     <- warm
4 connections  (4 partitions)  0.69 s
rows per partition: 6001, 5999, 5999, 6001
```
On a small embedded database, parallel reads gave no gain once warm. Parallelism pays off when the table is large and the database (ideally a replica) can serve several connections. Be careful not to overload a production primary.
