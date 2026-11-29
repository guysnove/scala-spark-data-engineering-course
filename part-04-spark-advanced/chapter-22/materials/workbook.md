# Chapter 22 Workbook — Catalyst, Spark Query Plans, and Performance Engineering

- **Video:** `Chapter_22_Catalyst_Spark_Query_Plans_and_Performance_Engineering.mp4`
- **Code:** `code/catalyst` (package `opt`); `code/solutions` (reuses `opt.*`, runs in `../catalyst`).
- **Versions:** Spark 4.2.1 (Scala API, `local[2]`), spark-hive (Derby metastore for table statistics), Scala 2.13.18, Java 21, sbt 1.13.1. No PySpark.
- **Data:** synthetic, from `opt.MakeData`: 3M claims (9 columns incl. a wide `notes` column) plus a date-sorted copy with 1 MB row groups; 2,000 providers; 50,000 members.

## Setup
`cd code/catalyst && sbt "runMain opt.MakeData"`

## Walkthrough
| Program | Shows | Key numbers in our run |
|---|---|---|
| `opt.Plans` | parsed, analyzed, optimized, physical plans; `explain("formatted")`; an analysis error | `1 + 1 = 2` folded away; 4 of 9 columns scanned; BroadcastHashJoin |
| `opt.Rules` | folding, pushdown, pruning; benchmarked | pushdown: 13,966 vs 3,000,000 rows (time within noise); pruning: 1.5 s vs 9.7 s median |
| `opt.Stats` | `ANALYZE TABLE`, estimates with and without CBO, join order | members filter est. 7,247 (true 7,149); top join est. 485,849 (true 71,694); order unchanged |
| `opt.Joins` | strategies and hints | BHJ: 0 MB shuffled; SMJ / SHJ: 34.4 MB; same answer from all five; non-equi → BroadcastNestedLoopJoin |
| `opt.Aqe` | AQE switching SMJ → BHJ at run time | 22.2 s → 12.0 s; same answer |
| `opt.Memory java` / `kryo` | storage forms, caching, GC | DF cache 109 MB; RDD objects 800 MB; serialised Java 297 MB, Kryo 135 MB; cache reuse 35.8 s → 13.7 s; GC 4.2 s vs 0.1 s |
| `opt.Lineage` | checkpoint vs localCheckpoint | plan 203 operators vs 2; 25.3 s / 22.7 s / 13.4 s |
| `bin/run-with-heap.sh 1g opt.Oom <mode>` | OOM and its fixes | collect → OutOfMemoryError; guard → clear maxResultSize error; iterator and write succeed |
| `opt.Diagnose`, `opt.Pipeline` | the project | median 28.7 s → 4.6 s (6.3×); shuffle 157.5 MB → 0.1 MB; identical 108 rows |

## Questions
1. In the analyzed plan, why does every column carry a `#number`?
2. Why didn't pushdown make the one-day query faster here, and when would it?
3. Why was the top join's CBO estimate so far from reality?
4. When would you use `localCheckpoint` rather than `checkpoint`?
5. Which single change in the project saved the most time (see Independent A)?
