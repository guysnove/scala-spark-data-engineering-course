# Production readiness review: claims platform 1.4.1

A production readiness review asks one question before a system is trusted with real work: **when it breaks, will we
know, and can we fix it?** Each answer below links to evidence. "No" is an allowed answer. It becomes an action with an owner.

Reviewed: 6 December 2026, dev environment (`claims_dev`). Production still runs 1.2.0 (Chapter 28).

| # | Question | Answer | Evidence |
|---|---|---|---|
| 1 | Is every change built, tested and deployed the same way? | Yes | GitHub Actions workflow; `ops/ci_deploy.sh` (Chapter 28) |
| 2 | Are the tests run on every change, including data logic? | Yes, 54 tests | `sbt test`; `ChecksSpec`, `MonitorSpec`, `StageMetricsSpec` are new |
| 3 | Is every deployment checked against a known answer? | Yes, 7 checks | `ops/validate_deploy.sh` |
| 4 | Do we have SLOs, written down and measured? | Yes, 7 checks | `obs.Slo`, `obs.Checks`; results in `ops.health` |
| 5 | Will a failure be noticed without a person looking? | Partly | A CRITICAL check fails the run, and failed runs show in the Jobs UI and API. **No notification is sent to a person** (no destination configured in this course). |
| 6 | Is a "successful" run with wrong data detected? | Yes, since 1.4.1 | Incident 1: `mean_amount`, then `silver_vs_bronze` |
| 7 | Can a person see the system's state at a glance? | Yes | Dashboard *Claims operations (dev)*: runs, checks, alerts, time per step |
| 8 | Are logs structured and kept? | Yes | One JSON line per event (ts, level, component); driver logs in `/Volumes/claims_dev/ops/logs` |
| 9 | Are Spark execution metrics kept per run? | Yes | `ops.stage_metrics` (from the `StageMetrics` listener) |
| 10 | Is there a runbook for every alert? | Yes | `runbooks/` |
| 11 | Are retries safe, and limited? | Yes | All writes idempotent; `load` retries once after 2 minutes; job timeout 1 hour |
| 12 | Can we recover data from a bad load? | Yes, tested | Incident 1: Delta `RESTORE` + reload, verified by every check |
| 13 | Can we reprocess a day? | Yes, tested | Day 4 loaded three times; the results were identical each time |
| 14 | Do we know what it costs, from the bill? | Partly | `ops/cost.sh` reads Azure Cost Management for the course resource group. The VMs' cost needs Cost Management Reader on the subscription. |
| 15 | Is capacity known for 10× the data? | Estimated, not tested | The chapter's capacity estimate, from measured stage metrics |
| 16 | Is the performance baseline fair? | **No** | `duration` compares a cold daily run with warm runs (a false WARNING). Action: separate baselines per job. |
| 17 | Is input validated against an agreed contract? | **No** | Incident 1, root cause 5. Action: agree the file format with the sender. |
| 18 | Does anyone get paged at night? | **No** (course) | In a company: an on-call rotation and a notification destination for job failures |

Decision: **ready for dev and QA; not for production** until 5, 16 and 17 are closed.
