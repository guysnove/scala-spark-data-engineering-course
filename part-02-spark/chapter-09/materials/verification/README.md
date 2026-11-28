# Chapter 9 — Verification record (28 November 2026)

## Environment
- Linux, 2 CPU cores, shared with video rendering during the recording
- OpenJDK 21.0.12, sbt 1.13.1, Scala 2.13.18
- Apache Spark 4.2.1: the official `spark-4.2.1-bin-hadoop3` distribution from dlcdn.apache.org. Its SHA-512 was verified ("OK").
- VS Code (code-server) 1.117 with Metals; Chromium for the web UIs

## Performed (real; logs in `chapter_runs.log` and `solutions_run.log`)
- The cluster: a Spark standalone master, 2 workers (1 core and 1200 MiB each) and the History Server, all on one machine. Executors ran as separate JVM processes.
- spark-shell against the cluster (Guided 1).
- spark-submit of every program.
- The Spark UI (port 4040), the master and worker UIs, and History Server pages, captured from real runs.
- A simulated executor crash, using `Runtime.halt` in a task and clearly marked in the code. Spark's recovery output is real.
- Dynamic allocation with two idle timeouts.
- All the exercise solutions.

## Not performed (documented)
- Multi-machine clusters, YARN, Kubernetes, managed platforms and cluster deploy mode.
- The Windows start-up commands are given as instructions; they were not run.

## Presentation notes
- Stack-trace lines, blank lines and the incubator-module warning were filtered out of the displayed terminal output. Full logs are produced by re-running.
- The Pipeline runs were submitted with an optional `--name` flag. Because the program sets `appName`, all three runs appear as "revenue-report". The History Server pages were matched to the runs by start time. The final, displayed runs were made without `--name`.
- The two tall SQL plan graphs are real History Server screenshots, split into three columns to fit the screen.
- In the "What just happened" diagram, which map outputs lived on which executor is an illustration. The counts (2 lost, 2 recomputed) come from the run.

## Data and case study
- All data is synthetic, written by `Generate.scala`.
- Case-study figures come from the Databricks engineering blog (10 Oct 2014) and the Apache Spark news item on the Daytona GraySort 100 TB benchmark.
