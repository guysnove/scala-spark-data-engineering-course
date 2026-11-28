# Chapter 1 Workbook — Introduction to Programming, Data Engineering, and Big Data

Course: *Complete Scala, Apache Spark, and Enterprise Data Engineering: From Zero to Advanced Production Systems*
Video: `Chapter_01_Introduction_to_Programming_Data_Engineering_and_Big_Data.mp4` (chapter markers at each section)

## How to use this workbook
1. Watch a section of the video (the chapter markers jump straight to it).
2. Answer the checkpoint question **before** the video reveals it.
3. Do the guided exercises with the video paused. Then try the independent exercises **before** opening `solutions.md`.
4. Every number in the video came from a real run on the course machine. If your run gives different numbers, that is a reason to investigate, not to give up. The machine and versions are listed at the end.

## Learning objectives
By the end of this chapter you can:
- explain how a computer works: processor, memory, storage, input and output;
- explain what programs and programming languages are, and what compiling means;
- explain what the Java Virtual Machine (JVM) is, and where Scala fits;
- describe data (structured, semi-structured, unstructured), data types, null and metadata;
- explain what databases do; read a simple SQL query; tell OLTP from OLAP;
- explain data engineering, pipelines, ETL vs ELT, and batch vs streaming;
- tell a data warehouse from a data lake and a lakehouse; explain bronze, silver and gold;
- explain why distributed computing and Apache Spark exist: partitions, tasks and shuffles;
- describe how Scala, Spark, Delta Lake, Databricks and Azure fit together, and what data engineers do.

## Section notes (one line each — re-watch the section if a line is not clear)
| Section | The idea to keep |
|---|---|
| How computers work | Processor (works), memory (fast, temporary), storage (slow, permanent), network. Everything is bytes. Memory is about 1,000× faster than an SSD. |
| Hardware and software | Layers: your program → JVM → operating system → hardware. OS ideas: files, processes, network connections. Git records every change. |
| What programming means | A program is a recipe precise enough for a machine with no common sense. Write the algorithm in plain words first; trace it by hand. |
| Languages and compilation | Machine code → assembly → high-level → query languages. Scala is compiled ahead of time, so type mistakes are found before the program runs. |
| The JVM | `scalac` turns `.scala` into `.class` bytecode (starts with `CA FE BA BE`). Any JVM runs it. The JVM loads classes, JIT-compiles, manages memory, checks safety. |
| Introduction to Scala | OOP + functional; runs on the JVM; Spark is written mostly in Scala. This course uses Scala 2.13 (Spark 4 is built for it). |
| What data is | Value → record → dataset; metadata. Structured / semi-structured / unstructured. Types: integer, decimal, string, boolean, timestamp. Money: never `Double`. Null ≠ 0 ≠ "". CSV traps. Row vs column storage. |
| Databases | Tables, schema, primary and foreign keys, SQL. An inner join silently drops rows whose key is null. OLTP runs the business; OLAP analyses it. |
| Data engineering | Pipelines: ingest → transform → store → serve. ETL vs ELT. Batch vs streaming: choose by how fresh the answer must be. Write a specification first. Six data quality dimensions. |
| Warehouses, lakes, lakehouses | Warehouse = strict, analytical; lake = cheap files; lakehouse = files + table layer (Delta Lake). Medallion: bronze (raw), silver (clean + quarantine), gold (business). |
| Spark and distributed computing | Partitions → tasks; more cores = more tasks at once; combining needs a shuffle (expensive). DataFrames; lazy evaluation. Driver, cluster manager, executors. Spark UI. |
| How it fits together | Scala (language) → Spark (engine) → Delta (tables) → Databricks (managed Spark) → Azure (cloud). Cloud costs: pay for what runs; auto-termination; budgets. |
| Hands-on pipeline | Generate synthetic data → bronze → silver (types, rules, quarantine, de-duplicate) → gold. ANSI mode stops on bad input; use `try_*` and quarantine. Reconcile counts. |
| Case studies | PHE 2020: rows silently cut off by the 65,536-row `.xls` limit. Mars Climate Orbiter 1999: unit (metadata) mismatch between two systems. |

## Real results from the course machine (for checking your own runs)
| Run | Result |
|---|---|
| `sbt run` in `hello/` | `3 orders at 25 each: 75` |
| `GenerateData` | 8 stores, 60 products, 1,047,860 sales over 7 days (6,250 broken on purpose) |
| Landing folder | 7 files, 51 MB, 1,050,023 lines (1,050,016 records + 7 headers) |
| `RetailPipeline` (fixed) | arrived 1,050,016 · clean 1,041,610 · set aside 6,263 (quantity 3,074 · missing store 2,101 · impossible date 1,088) |
| Duplicates (Peek) | 2,156 ids sent twice in bronze; 2,143 removed from good rows; 13 were broken rows sent twice |
| 9 Nov gold | London £763,321.15 (36,381) · North £756,574.54 (36,003) · South West £763,848.35 (36,479) · Scotland £381,782.73 (18,162) · Wales £374,745.07 (18,012) |
| 9 Nov SQLite on raw data | South West £766,659.49 · London £765,730.41 · North £758,693.36 · Scotland £383,232.90 · Wales £375,875.99 |
| `ParallelDemo` 1 core (runs 2–3) | about 5.9 s |
| `ParallelDemo` 2 cores (runs 2–3) | about 4.2–4.4 s (≈1.35× faster) |
| `Money` | `0.1 + 0.2 = 0.30000000000000004`; a million 10p as Double ≠ £100,000.00; as BigDecimal = £100000.00 |

Your timings will differ (they depend on your computer). Your **counts and totals must match exactly**, because the data generator uses a fixed seed (42).

## Glossary
| Term | Meaning |
|---|---|
| Bytecode / JVM | the compiler's output / the virtual machine that runs it on any operating system |
| Schema | the names and types of a dataset's columns |
| Null | no value at all — not zero, not empty text |
| Primary key / foreign key | a row's unique id / a column pointing to another table's key |
| OLTP / OLAP | systems that run the business / systems that analyse it |
| ETL / ELT | transform before loading / load raw, then transform inside the platform |
| Batch / streaming | process chunks on a schedule / process each event as it arrives |
| Bronze / silver / gold | raw as received / clean and valid / business-ready summaries |
| Quarantine | where rows that break the rules are kept, with the reason |
| Partition / task | a piece of a dataset / the work Spark does on one piece |
| Shuffle | moving data between tasks so related rows meet — expensive |
| Delta Lake | a table layer on files: transactions, schema enforcement, history |
| Idempotent | running it again gives the same result |

## Troubleshooting
| You see | Likely cause | Fix |
|---|---|---|
| `sbt: command not found` | sbt not installed, or the terminal was opened before installing | install it (Chapter 2); open a new terminal |
| `UnsupportedClassVersionError` | Java older than the code needs | `java -version`; install JDK 21 |
| `java.lang.OutOfMemoryError: Java heap space` | Spark needs more memory | keep `-Xmx3g` in `build.sbt`; close other programs; or generate fewer days |
| `CANNOT_PARSE_TIMESTAMP` / `CAST_INVALID_INPUT` | invalid text in ANSI mode | `try_to_timestamp` / `try_cast`, then quarantine the nulls |
| Spark UI not on port 4040 | another Spark program uses 4040 | look for the port printed in the log (4041, 4042…) |
| `sqlite3: command not found` | SQLite not installed | Linux: `sudo apt install sqlite3`; macOS: already installed; Windows: download from sqlite.org |
| sbt asks "Multiple main classes detected" | the project has several programs | use `sbt "runMain retail.RetailPipeline data"` etc. |
| Totals differ from the video | different data | regenerate with the unchanged generator (seed 42) and re-run the pipeline |

## Environment used for every real run in this chapter
Linux (2 cores, 7 GB RAM) · OpenJDK 21.0.12 · sbt 1.13.1 · Scala 2.13.18 · Apache Spark 4.2.1 · Delta Lake 4.4.1 · SQLite 3 · VS Code 1.117.
See `course-manifest/compatibility-matrix.md` in the repository for why these versions were chosen.
