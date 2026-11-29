# Chapter 14 — Solutions

These are real runs from 29 Nov 2026 (local[2]). The full logs are in `verification/`.

## Guided 1–3 (done together)
See the video and `verification/chapter_runs.log`, sections `normalization`, `scddemo` and `p_report`.

Why does GOLD gain when claims are attributed by today's plan? Members moved into GOLD over time. Attributing their earlier claims (made under BRONZE or SILVER) to GOLD inflates GOLD and deflates the others by the same 5.10 M.

## Guided 4 — `TopProcedureCategories.scala`
```
|Central  |Laboratory|3992468.17|1  |
|Central  |Surgery   |3356443.09|2  |
... (8 regions; Laboratory then Surgery everywhere)
```

## Independent A — `PaymentLag.scala`
```
|Orthopaedics    |38386 |14.0 |22.1 |33 |   (all specialties ≈ 14 days to adjudicate, 22 to pay, p90 33)
claims not paid yet on 31 Oct 2026:
|PENDING|0-7  |7181 |   |PENDING|8-14 |1360 |   |PENDING|15-30 |309 |
|DENIED |30+  |14080|   ...
```
The specialties are equal because the synthetic generator does not vary payment speed. Denied claims are never paid: report them separately from pending ones.

## Independent B — `RollingPmpm.scala`
```
|North |202601 |2039.96 |2039.96 |
...
|North |202609 |1974.64 |2092.10 |
|North |202610 |634.36  |1564.50 |   <- October is incomplete (claims still pending)
```
The rolling value is sum(paid) ÷ sum(member months) over a `RANGE BETWEEN 2 PRECEDING AND CURRENT ROW` frame on a month index.

## Independent C — `PreventiveRate.scala`
```
|2025|South |1020|932|91.4|
...
|2026|West  |1013|864|85.3|
```
- **Denominator:** members enrolled at any time in the year, in the region valid in each enrolled month. A member who moved counts in both regions.
- **Numerator:** members with a Preventive claim in that year, in the region on the service date.

2026 is lower because it has only 10 months, and the latest are incomplete.
