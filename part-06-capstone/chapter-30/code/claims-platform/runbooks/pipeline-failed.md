# A daily run failed in the `load` task

1. **Read the error.** `databricks jobs get-run-output <task run id>`: the last lines say what failed.
   The driver log has a JSON line `"event":"failed"` with the error class and message.
2. **Was it retried?** The `load` task retries once. The 2-minute interval is counted from the *start* of the failed attempt, so after a slow cluster start the retry runs at once (incident 2). Two failed attempts mean the problem isn't a blip.
3. **Classify.**
   - `no input files for <day>`: the file isn't there. Go to [stale-data.md](stale-data.md).
   - `reconciliation failed`: rows were lost. Treat as CRITICAL data. Don't re-run before you know why.
   - Cluster or permission errors (`PERMISSION_DENIED`, `CLOUD_PROVIDER_LAUNCH_FAILURE`): infrastructure. Re-run once; if it fails again, escalate to the platform team.
4. **Fix the cause, then repair the run**, so only failed tasks run again, **and pass the day again**:
   `databricks jobs repair-run --json '{"run_id": <run id>, "rerun_all_failed_tasks": true, "job_parameters": {"day": "<day>"}}'`
   Without `job_parameters`, the repair in incident 2 ran with the job's *default* day, loaded the wrong day and reported
   success. Add `"latest_repair_id"` if the run was repaired before.
5. **Verify the right day.** The `monitor` task must pass, *for this day*: `ops.health` rows with this run's id and this `day`,
   every check `OK`. A green run is not enough (incident 2).

Why re-running is safe: every write is idempotent (bronze and quarantine replace the day; silver merges by version; gold is recomputed).
