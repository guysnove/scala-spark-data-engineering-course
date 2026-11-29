# Chapter 15 — Knowledge check (answers at the bottom)
1. An API returns 401 Unauthorized. Your client should… A) retry 5 times with backoff B) fail immediately C) wait for Retry-After D) skip the page
2. A 429 with Retry-After: 1 means… A) the token is wrong B) you are calling too fast: wait 1 second, then retry C) the page doesn't exist D) the server crashed
3. What can a high-watermark query never see? A) inserts B) updates C) deletes D) new columns
4. Where should an API token live? A) in the Scala code B) in build.sbt C) in an environment variable filled from a secret store D) in the README
5. Spark reads one large .csv.gz file with… A) one task B) one task per core C) one task per 128 MB D) it can't read gzip
6. To avoid reading a half-written file in a watched folder… A) read it twice B) copy to a temporary name, then rename atomically C) wait 5 seconds D) use gzip
7. A run failed after writing some rows. Safe recovery: A) run again and accept duplicates B) remove that run's output by run id, then run again C) delete the table D) edit rows by hand
8. Reconciliation means… A) re-reading all data daily B) comparing counts or sums between source and target, and explaining differences C) fixing schemas D) retrying failed pages

Answers: 1 B · 2 B · 3 C · 4 C · 5 A · 6 B · 7 B · 8 B
