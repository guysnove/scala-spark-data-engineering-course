# Runbooks: claims platform

A runbook is what the person on call follows at 3 a.m. Each one starts from **what they see** (an alert, a failed run),
and ends with **the data verified correct again**. Commands are run from the project folder on the course workstation.

| Severity | Meaning | Response |
|---|---|---|
| CRITICAL | Wrong or missing data could reach users. The monitor task failed the job run. | Act now. Stop downstream use if the data is wrong. |
| WARNING | Something drifted (volume, speed, quarantine 2-5%). The run continued. | Look the same day. |

| You see | Runbook |
|---|---|
| A daily run FAILED in the `load` task | [pipeline-failed.md](pipeline-failed.md) |
| `freshness` CRITICAL | [stale-data.md](stale-data.md) |
| `mean_amount`, `quarantine_rate` or `reconciliation` alert | [data-quality-alert.md](data-quality-alert.md) |
| `duration` WARNING, or a run marked unhealthy (over 20 minutes) | [slow-run.md](slow-run.md) |
| The bill is higher than expected | [cost-spike.md](cost-spike.md) |

Where things are:

- **Alerts**: `claims_<env>.ops.alerts`. **Every check**: `ops.health`. **Runs**: `ops.run_log`. **Spark metrics**: `ops.stage_metrics`.
- **Dashboard**: *Claims operations (&lt;env&gt;)* in Workspace › Shared.
- **Driver logs** (one JSON line per event): `/Volumes/claims_<env>/ops/logs/<cluster-id>/driver/stdout`.
- **Deployments**: `/Volumes/claims_<env>/ops/logs/deployments/`.

After every CRITICAL incident, write a short incident report: timeline, impact, root cause, fix, and actions. Blame-free.
