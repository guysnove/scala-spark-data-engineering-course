# Chapter 17 — Solutions

These are real runs from 29 Nov 2026. The full logs are in `verification/`.

## Guided 1–3 (done together)
See the video and `verification/chapter_runs.log`, sections `p_*`.

## Guided 4 — `AddSqlStep.scala`
```
2026-11-01  gold_payer_mix  SUCCEEDED  0 -> 0   nothing changed upstream: no dates to recompute
2026-11-02  gold_payer_mix  SUCCEEDED  6,119 -> 3   recomputed 2026-11-02
|2026-11-02|CASH     |1517 |61522.05 |25.1|
|2026-11-02|INSURANCE|1510 |60554.82 |24.7|
|2026-11-02|PUBLIC   |3092 |123103.17|50.2|
```
The step exists only as configuration. 1 Nov produced no rows: its latest silver run was the forced re-run, which changed nothing, so it affected no dates. A new table needs a rebuild mode (see the workbook extension).

## Independent A — `MissingFile.scala`
```
2026-11-08  bronze_dispensing  FAILED   FileNotFoundException: no file for 2026-11-08: …
2026-11-08  silver_products    SUCCEEDED
2026-11-08  silver_stores      SUCCEEDED
2026-11-08  silver_dispensing  BLOCKED  upstream failed: bronze_dispensing
2026-11-08  gold_*             BLOCKED  upstream failed: silver_dispensing
run returned ok = false
```

## Independent B — `LateArrivals.scala`
```
|2026-11-06 |2026-11-03|150 |3|                    (arrived_in_batch, event_date, rows, days_late)
|2026-11-06|2026-11-03,2026-11-06|                   (gold dates recomputed by the 6 Nov batch)
```
The first version of this query failed with a GROUP BY error (`datediff` used a column that was not grouped). It was fixed and re-run; both runs are recorded in the verification README.

## Independent C — `Reconcile.scala`
Every batch: bronze − duplicates = distinct transactions = silver rows (21–32 duplicates per day). Gold equals silver on all 7 dates: 1,656,916.43.
