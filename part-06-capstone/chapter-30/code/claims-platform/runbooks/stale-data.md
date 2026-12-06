# `freshness` is CRITICAL: a day isn't loaded

1. **Is the file in landing?** `az storage blob list --account-name stscalacourse1a4668 -c landing --prefix claims/claims_<day> --auth-mode login -o table`
2. **No file:** the sender is late. Tell the data's users (the dashboard shows the last day loaded). Contact the sender.
   Retries won't help: the job can't load a file that doesn't exist.
3. **File arrived:** repair the failed run, passing the day (see [pipeline-failed.md](pipeline-failed.md), step 4: without it,
   a repair uses the job's default day).
4. **Verify the day, not the run:** `ops.health` rows for this `day`: `freshness` OK, and every other check OK.

In production, a *file arrival trigger* starts the job when the file lands, instead of at a fixed time.
