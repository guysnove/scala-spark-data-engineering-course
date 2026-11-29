# Chapter 13 — Solutions

These are real runs from 28–29 Nov 2026 (local[2]). The full logs are in `verification/`.

## Guided 1–3 (done together)
See the video and `verification/chapter_runs.log`, sections `sqlsubqueries`, `sqlwindows`, `deltadml` and `deltahistory`.

What did the RESTORE also undo? It undid version 3, a correct single-row INSERT. Instead of restoring the whole table, you can re-insert only the deleted rows: `INSERT INTO t SELECT … FROM t VERSION AS OF 1 WHERE channel = 'STORE'`.

## Guided 4 — `TopProductsSql.scala`
```
|Books      |P168      |Product 168|1016237.76|1  |
|Books      |P054      |Product 54 |971728.70 |2  |
... (2 per category, 6 categories)
same answer: true
same physical operators: true
```

## Independent A — `StatusTransitions.scala`
```
first daily load: version 3
|PLACED|DELIVERED| 20000|
orders_added_since: 40000
```
The only transitions are day 1's new orders: they were PLACED at version 3 and DELIVERED by day 3. The 40,000 orders added since are days 2 and 3. Day 2's orders went from PLACED to SHIPPED, but they were not in version 3, so they appear only as additions.

## Independent B — `EraseAndVacuum.scala`
```
before: 1 row for C01234
after DELETE: now 0, but VERSION AS OF 0 still has 1
Deleted 1 files and directories in a total of 1 directories.
after VACUUM, VERSION AS OF 0 -> cannot be read: [FAILED_READ_FILE.FILE_NOT_EXIST] …
```
A DELETE only removes the data from the current version. VACUUM removes the old files. Production keeps the 7-day retention, so plan erasure deadlines around it. This is a technical illustration, not legal advice.

## Independent C — `GuardedMerge.scala`
```
MERGE the whole batch -> REJECTED: [DELTA_VIOLATE_CONSTRAINT_WITH_VALUES] CHECK constraint positive_amount …
rows added: 0 (all or nothing)
num_inserted_rows 997
rows added: 997; quarantined: 3
```
