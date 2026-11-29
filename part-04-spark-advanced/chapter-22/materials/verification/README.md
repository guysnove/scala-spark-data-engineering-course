# Chapter 22 — Verification record (29 November 2026)

## Environment
- Linux, 2 cores (shared with video rendering); OpenJDK 21; sbt 1.13.1; Scala 2.13.18
- Spark 4.2.1 `local[2]`, 2 GB heap (1 GB for the OOM runs, via `bin/run-with-heap.sh`), spark-hive with a local Derby metastore
- Spark UI: History Server replaying event logs; Chromium (Playwright) screenshots; VS Code (code-server) 1.117 with Metals

## Performed (everything shown in the video is real output)
`MakeData`, `Plans`, `Rules`, `Stats`, `Joins`, `Aqe`, `Memory java`, `Memory kryo`, `Lineage`, `Oom` (collect, guard, iterator, write at 1 GB), `Diagnose`, `Pipeline` (benchmark + verification: 0 differing rows); solutions `Ablation` (all outputs identical), `StatsBroadcast`, `Serializers java/kryo`. Logs: `chapter_runs.log`, `solutions_run.log`; UI screenshots in `spark-ui/`.

## Not performed (documented only)
- Executor configuration on a cluster (executor memory/cores/instances, memoryOverhead, dynamic allocation): described; everything ran in local mode (driver = executor).
- Histograms for CBO (`spark.sql.statistics.histogram.enabled`), off-heap storage: described only.
- The case study (Cloudflare 2019) is reported from Cloudflare's published post.
- Azure: not used (documented-only until a subscription and spending limit are agreed; Chapter 26).

## Findings recorded honestly
- **Bytes-read metric dropped.** A check showed Spark's input `bytesRead` task metric reporting ~0.4 MB for scans that clearly read far more (local Parquet), so the chapter reports rows read and time instead (noted in `Metrics.scala`).
- **Pushdown didn't save time here.** Rows read fell from 3,000,000 to 13,966, but the median time was 1.8 s vs 1.4 s (within noise; 64 small tasks dominate). The video says so.
- **CBO estimates.** Filter estimates were close (7,247 vs 7,149; 736 vs 741); the 3-way join estimate was 485,849 vs 71,694 actual. CBO kept the written join order. Reported as measured.
- **Out of memory.** Trial runs at 512 MB and 768 MB produced messy failures (`unread block data`, OOMs in unrelated threads); the recorded run used 1 GB, where the OOM was caught cleanly. The video mentions the trials.
- **Timing variance.** The project's inefficient runs ranged 20.7–32.0 s; Independent A's baseline median was 22.6 s vs the project's 28.7 s (different runs). Medians and repeated runs are used throughout; counts and bytes are deterministic.
- **Capture problems fixed.** A build helper in `project/Opens.scala` couldn't be compiled (sbt compiler-bridge retrieval failed) and was inlined into `build.sbt`. Kryo's registrator method name was corrected (`registerClasses`). Stale History Server JVMs from Chapter 21 held port 18080, so the first UI capture queried the wrong server; they were stopped and the capture repeated. An Environment-tab screenshot was dropped (its collapsed tables couldn't be filtered reliably).
- `org.apache.spark.perfcourse.Bus` uses an internal Spark API (`listenerBus.waitUntilEmpty`), labelled in the code.

## Data and sources
All data synthetic. Case study: Cloudflare, "Details of the Cloudflare outage on July 2, 2019".
