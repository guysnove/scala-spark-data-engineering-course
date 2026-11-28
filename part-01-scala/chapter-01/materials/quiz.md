# Chapter 1 — Knowledge check

Answer first; answers and explanations are at the bottom.

1. What does the Java Virtual Machine run?
   A) Scala source code directly · B) Bytecode in .class files, produced by the compiler · C) Python scripts · D) Only machine code for Intel processors
2. A file of JSON orders, each with a nested customer and a variable-length list of items, is…
   A) Structured · B) Semi-structured · C) Unstructured · D) A relational table
3. In the medallion architecture, where do rows that break the quality rules go?
   A) They are deleted · B) Gold · C) A quarantine table, with the reason · D) Back to the source system automatically
4. Our first pipeline run stopped with `CANNOT_PARSE_TIMESTAMP`. Why?
   A) Spark can't read CSV · B) Spark 4's ANSI mode refuses invalid text like "25:61" instead of inventing a value · C) The computer ran out of memory · D) Delta Lake was the wrong version
5. With 1 core the demo's steady runs took about 5.9 s; with 2 cores about 4.3 s. Why not 2.95 s?
   A) Spark ignores the second core · B) Some work can't be split, and the cores are shared with everything else · C) The data changed between runs · D) Two cores are always slower
6. Why does a Delta table have a `_delta_log` folder?
   A) To store error messages · B) It records every change as a numbered transaction: the table's history · C) It holds a backup copy of the CSV files · D) Spark needs it for logging
7. A manager asks for "daily revenue by region". Which question should you ask first?
   A) Which programming language to use · B) What exactly counts as revenue: VAT, refunds, discounts? · C) How many servers to buy · D) Whether to use dark mode
8. Reading 1 TB at 200 MB/s takes about 83 minutes on one machine. With 100 machines each reading its share, roughly…
   A) 83 minutes · B) About 50 seconds · C) About 8 seconds · D) Exactly 1 minute

Checkpoint questions from the video (also worth re-trying): improving a program that reads a 2 GB file 10 times; why compile-time type checks matter; running a .class file compiled on a Mac on Linux; the shape of JSON insurance claims; "12" in a CSV; storing store_id instead of names; an inner join with a null key; ETL vs ELT; the layer that holds raw rows; 200 partitions on 50 cores; counting before a shuffle.

---
## Answers
1. **B.** The compiler turns Scala into bytecode; the JVM turns bytecode into the machine code of whatever computer it runs on.
2. **B.** Named fields (so not unstructured), but nested and variable (so not a simple table).
3. **C.** Kept with the reason, so nothing is lost silently and the counts still reconcile.
4. **B.** ANSI mode fails loudly on invalid input. We used `try_to_timestamp` and quarantined the resulting nulls.
5. **B.** Scheduling and combining results can't be split; the cores are shared. Real speed-ups are never perfect — measure them.
6. **B.** The log is the table's transaction record: it gives all-or-nothing writes and history (time travel).
7. **B.** A perfectly engineered pipeline that computes the wrong definition is still wrong. Specify before you build.
8. **B.** 83 minutes ÷ 100 ≈ 50 seconds (ideal; a little more in practice for coordination).
