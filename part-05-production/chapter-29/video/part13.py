from common import *

SCENES = [
qz(1, "The load succeeded, but the day's amounts were 100× too large. What caught it?", ["the job's exit code", "the monitor's mean_amount check, comparing with earlier days", "the CHECK constraints", "nothing"], 1,
   "Judge the data, not the job.", "Question one. On day four, the load task succeeded, but every amount was a hundred times too large. What caught it?", "B: the monitor's mean amount check, comparing the day's distribution with earlier days. The job itself was green."),
qz(2, "Why does the monitor task use run_if: ALL_DONE?", ["it's faster", "Databricks requires it", "so it runs even when the load failed", "to retry the load"], 2,
   "Most needed after a failure.", "Question two. Why does the monitor task run if all done?", "C: so that it runs even when the load failed. That's when you most need it."),
qz(3, "Why didn't re-running day 4 with the corrected file fix silver?", ["the merge only updates a claim with a higher version or a later update time", "the file was still wrong", "silver was locked", "the monitor stopped it"], 0,
   "Idempotent isn't the same as corrective.", "Question three. Why didn't re-running day four with the corrected file fix silver?", "A: the merge updates a claim only with a higher version or a later update time; the corrected rows had neither."),
qz(4, "How was silver recovered?", ["deleted and rebuilt by hand", "a backup from last week", "the monitor fixed it", "RESTORE to the version before the bad load, then reload the day"], 3,
   "Time travel, then replay.", "Question four. How was silver recovered?", "D: restored, by its owner, to the version before the bad load, then day four was loaded again from the corrected file."),
qz(5, "The retry started 1 second after the failure, not 2 minutes. Why?", ["a bug in Databricks", "the interval counts from the start of the failed attempt", "max_retries was 0", "the cluster was warm"], 1,
   "Read what your settings really mean.", "Question five. The retry started one second after the failure, although we asked for two minutes. Why?", "B: Databricks counts the retry interval from the start of the failed attempt, and that attempt had spent seven minutes starting its cluster."),
qz(6, "The first repair of day 5 was green. What was wrong?", ["nothing", "it loaded day 5 twice", "it used the job parameter's default day and loaded day 4", "it skipped the monitor"], 2,
   "Verify the day, not the run.", "Question six. The first repair of the day five run succeeded. What was wrong?", "C: without job parameters, it ran with the default day, and loaded day four again. Day five was still missing."),
qz(7, "What was 89% of this course's Databricks bill?", ["the serverless SQL warehouse", "the job clusters", "storage", "the dashboard"], 0,
   "Measure before you optimize.", "Question seven. According to Azure's bill, what was eighty nine percent of the Databricks cost?", "A: the serverless SQL warehouse, mostly idle minutes before auto stop. Now one minute instead of five."),
qz(8, "The duration WARNING on daily loads was…", ["a code regression in 1.4", "too much data", "a slow disk", "a cold run compared with warm runs"], 3,
   "Compare like with like.", "Question eight. The duration warning on the daily loads was caused by what?", "D: every daily load runs on a new, cold cluster, and the baseline came from warm runs. An unfair comparison, not a regression."),
]
