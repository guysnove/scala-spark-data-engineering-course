# Chapter 29 Workbook: Data Observability, Reliability, Cost, and Production Operations

- **Video:** `Chapter_29_Data_Observability_Reliability_Cost_and_Production_Operations.mp4`
- **Code:** `code/claims-platform`, version **1.4.1**: the Chapter 28 project plus:
  - `obs.StageMetrics`: a Spark listener that keeps execution metrics per stage (table `ops.stage_metrics`).
  - `obs.Slo`, `obs.Checks`: service level objectives and 7 checks, as pure functions.
  - `obs.Monitor`: the monitor task; writes `ops.health` and `ops.alerts`, and fails the run on a CRITICAL check.
  - `cloud.Log`: every log line now starts with `ts`, `level` and `component`.
  - `databricks.yml`: a `monitor` task after the 3-day job, and a new daily job `claims-daily-<env>` (parameter `day`, a retry, a timeout, a health rule).
  - `infra/sql/60-observability.sql` and `infra/60-observability.sh`: the ops tables, created by their owner.
  - `ops/dashboard/`: the dashboard's SQL and `publish.py` (Lakeview API). `ops/cost.sh`: Azure Cost Management.
  - `runbooks/`: five runbooks. `docs/production-readiness-review.md`.
  - `MakeData`: `--days=5`, `--only=`, and `--cents=` (the incident file).
  - `code/solutions/`: the three independent exercises, with tests.
- **Recorded:** `recorded/`, containing:
  - `deploy/`: the 1.4.0 deployment log;
  - `incident1/` and `incident2/`: timelines, Jobs API runs, health rows, diagnosis queries, Delta history, driver log lines, and **an incident report for each**;
  - `perf/`: stage metrics and run times;
  - `cost/`: the warehouse change.
- **Versions:** Databricks Runtime 18 LTS (Spark 4.1.0, Scala 2.13.16, JDK 21); sbt 1.13.1; ScalaTest 3.2.19; Databricks CLI 1.30.0.
- **Where it ran:** the dev environment (`claims_dev`) only. Production stays on 1.2.0.
- **Data:** synthetic only.

## The monitor's 7 checks (`obs.Checks`, objectives in `obs.Slo`)
| Check | Severity | Passes when |
|---|---|---|
| freshness | CRITICAL | the day has a successful load |
| reconciliation | CRITICAL | valid + quarantined = read |
| quarantine_rate | WARNING; CRITICAL above 5% | ≤ 2% of rows quarantined |
| volume | WARNING | rows within ±30% of the median of up to 7 earlier days |
| mean_amount | CRITICAL | mean amount within ±25% of the median of earlier days |
| silver_vs_bronze (1.4.1) | CRITICAL | silver's mean amount for the day's file within ±5% of the file's |
| duration | WARNING | ≤ 1.5 × the recent median, and ≤ 15 minutes |

A check never compares a day with itself: the baseline is earlier days only. With no history, a drift check passes and says "first day: baseline only".

## Incident 1: amounts in cents (6 Dec, 15:52–16:20 UTC)
1. The bad file landed. The load **succeeded**. The monitor failed the run 21 s later (`mean_amount` $124,871.10 vs $1,250.13).
2. Diagnosis by queries:
   - bronze per day: 1,139 amounts with a decimal point on day 4, against about 299,500 on other days;
   - the raw text: `143830`;
   - Delta history: version 56 inserted 222,567 claims and overwrote 58,961;
   - gold: November paid $716.9M.
3. A re-run with the corrected file: every check OK, but silver kept the bad rows (the merge's version rule). This was a blind spot.
4. 1.4.1 added `silver_vs_bronze`, and it caught the broken state.
5. `RESTORE TABLE … TO VERSION AS OF 55` (by the owner), then reload. All 7 checks OK; November paid $13.4M.

## Incident 2: the late file (6 Dec, 16:21–16:42 UTC)
1. The run started without the file. The load failed after a 411 s cluster start.
2. The retry ran 1 s later: Databricks counts `min_retry_interval_millis` from the **start** of the failed attempt.
3. The monitor raised `freshness` CRITICAL.
4. The file arrived. `repair-run --rerun-all-failed-tasks` came back **green, but it loaded day 4**: the repair used the job parameter's default.
5. A second repair, with `job_parameters: {day: 2026-11-05}`, loaded day 5. All checks OK.

## Performance, capacity, cost: measured
- **Daily load (day 4):**
  - 54 stages, 122 tasks;
  - 52.7 s executor time, 28.1 s CPU, 3.5 s GC;
  - 56 s wall on 4 cores, so about 23% busy;
  - peak task memory 264 MB, no spill.
- **Cold vs warm:** day 1 of the 3-day job took 49.6 s; days 2 and 3, 29.6 s and 25.9 s; daily (cold) loads, 52–56 s. The `duration` warning compared a cold run with warm runs.
- **Cluster start:** 111 s (once 411 s), about half of a short run's billed time.
- **Bill (Azure Cost Management, course resource group, to 6 Dec):**
  - Azure Databricks $8.42;
  - of which the serverless SQL warehouse is $7.51 (89%);
  - jobs compute is $0.35 for 1.17 DBU, so $0.30/DBU.
  - Warehouse auto-stop was changed from 5 minutes to 1.
- **Not visible:** VM cost, in the managed resource group. It needs Cost Management Reader on the subscription.

## Summary
- A green job can deliver wrong data, so monitor the data itself: freshness, volume, distribution, schema, lineage.
- Structured logs and Spark metrics, kept as tables you can query.
- SLOs as code: pure, tested checks; a CRITICAL check fails the run.
- In an incident: detect, contain, diagnose with queries, recover, verify, then write a blame-free report.
- Retries are for blips; a repair needs the right parameters; verify the day, not the run.
- When a re-run can't correct data: restore, then reload.
- Compare like with like before calling something a regression.
- Read costs from the bill.
