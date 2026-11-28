# Chapter 1 — Introduction to Programming, Data Engineering, and Big Data

| Folder | What it is |
|---|---|
| `hello/` | the first Scala program (`Hello`) and the money demo (`Money`) — `sbt run`, `sbt "runMain Money"` |
| `data-samples/` | one small example of each shape of data: CSV, JSON, text, image |
| `retail-pipeline/` | synthetic Northwind data generator, the bronze → silver → gold pipeline, `Peek`, `SqlDemo`, `ParallelDemo`, `profile.sh` |
| `database/` | SQLite scripts: build `shop.db` from the CSVs, revenue by region |
| `solutions/` | solution code for the exercises |
| `materials/` | workbook, exercises, solutions, quiz, references, verification record |

Quick start (after Chapter 2's setup: JDK 21, sbt):
```bash
cd retail-pipeline
sbt "runMain retail.GenerateData data"     # synthetic data, seed 42
sbt "runMain retail.RetailPipeline data"   # bronze, silver (+ quarantine), gold
sbt "runMain retail.Peek data"             # look inside the tables
```
Versions: Scala 2.13.18, Spark 4.2.1, Delta Lake 4.4.1, sbt 1.13.1, Java 21. All data is synthetic.
`RetailPipeline` needs about 3 GB of memory for Spark (set in `build.sbt`).
