# Chapter 29 Quiz (answers at the end)
1. The load succeeded, but the day's amounts were 100× too large. What caught it? (a) the job's exit code (b) the monitor's mean_amount check, comparing with earlier days (c) the CHECK constraints (d) nothing
2. Why does the monitor task use `run_if: ALL_DONE`? (a) it's faster (b) Databricks requires it (c) so it runs even when the load failed (d) to retry the load
3. Why didn't re-running day 4 with the corrected file fix silver? (a) the merge only updates a claim with a higher version or a later update time (b) the file was still wrong (c) silver was locked (d) the monitor stopped it
4. How was silver recovered? (a) deleted and rebuilt by hand (b) a backup from last week (c) the monitor fixed it (d) RESTORE to the version before the bad load, then reload the day
5. The retry started 1 second after the failure, not 2 minutes. Why? (a) a bug in Databricks (b) the interval counts from the start of the failed attempt (c) max_retries was 0 (d) the cluster was warm
6. The first repair of day 5 was green. What was wrong? (a) nothing (b) it loaded day 5 twice (c) it used the job parameter's default day and loaded day 4 (d) it skipped the monitor
7. What was 89% of this course's Databricks bill? (a) the serverless SQL warehouse (b) the job clusters (c) storage (d) the dashboard
8. The duration WARNING on daily loads was… (a) a code regression in 1.4 (b) too much data (c) a slow disk (d) a cold run compared with warm runs

**Answers:** 1 b · 2 c · 3 a · 4 d · 5 b · 6 c · 7 a · 8 d
