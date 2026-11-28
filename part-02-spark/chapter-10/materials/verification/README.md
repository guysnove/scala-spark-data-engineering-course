# Chapter 10 — Verification record (28 November 2026)

## Environment
- Linux, 2 CPU cores, shared with video rendering.
- OpenJDK 21.0.12, sbt 1.13.1, Scala 2.13.18.
- Apache Spark 4.2.1 (spark-sql), run in local[2] through `sbt run`.
- VS Code (code-server) 1.117 with Metals.

## Performed
Every program in `code/spark-apis` and `code/solutions` was run for real; the outputs are in `chapter_runs.log` and `solutions_run.log`. This includes:
- the compile error shown in VS Code (a temporary `Typo.scala`, deleted afterwards);
- the Spark UI Storage tab screenshot.

## Presentation notes
- The query plans on screen are trimmed for readability: expression ids (`#12`), plan ids and file paths were removed, and long lines were cut. The full plans are written by `Compare` to `out/plans/`.
- In the first version of `Compare`, each DataFrame was a `val`. Repeated runs then reused shuffle results and reported about 0.15 s. It was changed so that every run builds a fresh query (a `def`), and only those runs are reported.
- In the Storage-tab run, Spark evicted the MEMORY_ONLY_SER RDD. The program's own listing confirms that only two datasets remained, and the video says so.

## Data and sources
- All data is synthetic.
- Case-study figures come from the Databricks blog post of 17 Feb 2015, quoted as published.
