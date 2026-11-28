# Chapter 8 — Verification record (28 November 2026)

Environment: Linux, 2 CPU cores (shared with other work during recording; the load average is recorded) · OpenJDK 21.0.12 · sbt 1.13.1 · Scala 2.13.18 · Apache Spark 4.2.1 (spark-sql, local mode) · VS Code (code-server) 1.117 · Metals 1.72.0 · Chromium (for the Spark UI screenshots).

Performed (real, captured in `chapter_runs.log`):
- Data generation (6,000,000 synthetic rows).
- Single-machine runs: the real OutOfMemoryError, and streaming.
- Spark runs on local[1] and local[2].
- Partitions and lineage output.
- A simulated task failure and its automatic retry.
- CSV vs Parquet.
- Caching.
- The live Spark UI (Jobs, Stages, Stage 0 tasks, Executors, SQL plan).
- Guided 1 and Guided 4 in VS Code.
- All solutions (`solutions_run.log`).

Conceptual or documented, not performed:
- Multi-machine clusters, HDFS, YARN, Kubernetes and managed cloud services. This course does not run a real cluster; local mode runs executors as threads in one JVM, and the narration says so.
- Two figures are calculations, not measurements, and are labelled as such in the video and materials: the single-machine extrapolation (≈10 s per GB) and the read-time table.
- The latency table gives approximate orders of magnitude.

Honesty note: on this 2-core machine, Spark was slower than plain Scala for 258 MB, and local[2] was not faster than local[1]. The video reports this and explains why.

Case study figures come from Dean & Ghemawat, OSDI 2004.
All data is synthetic.
