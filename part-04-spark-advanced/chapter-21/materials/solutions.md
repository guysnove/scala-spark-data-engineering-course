# Chapter 21 — Solutions

These are real runs from 29 Nov 2026. The full output is in `verification/solutions_run.log`.

## Guided 1–4 (done together)
See the video, `verification/chapter_runs.log` and `verification/spark-ui/`.

## Independent A — `solutions/SkewedWindow.scala`
| Approach | secs | Shuffle | Notes |
|---|---|---|---|
| window, `row_number` = 1 | 13.7 | 0.5 MB | reduce tasks read at most 3,336 records |
| salted two-step window | 14.3 | 7.4 MB | salting made it *worse* |
| aggregate `max(struct(service_date, claim_id))` | 8.0 | 0.4 MB | simplest |
| running total per provider | 15.4 | 53.1 MB | **skewed:** 1,274,695 vs median 255,507 records; 4.7 s vs 1.6 s |

All three latest-claim methods agree: 2,000 providers. P00001's latest claim is C02999239 (2026-10-31).

**Finding:** the plan contains `WindowGroupLimit`. Since Spark 3.5, a filter on `row_number`/`rank` ≤ N is also applied on the map side, before the shuffle, so the "skewed" top-1 window wasn't skewed.

A running total needs every row, so its skew is real. The lessons:
- Measure before you fix.
- For top-N per key, an aggregate is simple.
- For per-row windows on a hot key, ask whether you need them per row, or salt by a time period.

## Independent B — `solutions/ShufflePartitions.scala`
| shuffle.partitions | AQE | secs | tasks | reduce tasks | shuffle per reduce task |
|---|---|---|---|---|---|
| 2 | off | 18.9 | 15 | 2 | 5.5 MB |
| 8 | off | 6.0 | 21 | 8 | 1.4 MB |
| 64 | off | 9.1 | 77 | 64 | 0.2 MB |
| 400 | off | 11.8 | 413 | 400 | ~0 MB |
| 400 | on | 7.1 | 15 | 2 (coalesced) | 6.2 MB |

Set the number generously and let AQE coalesce. The times are noisy on a shared machine, but the shape of the results is not.

## Independent C — `solutions/Compact.scala`
Arguments: `data/claims_small_files service_month 1`.
- **Before:** 1,408 files, about 46 KB each, 63.9 MB in total.
- **After:** 66 files, about 851 KB each (3 per month), 54.9 MB in total.
- **Check:** 3,000,000 rows before and after, and the same total amount (3061752951.79). `identical: true`.

It writes to `<path>_compacted`. Swap the folders only after the check passes. In Delta Lake, `OPTIMIZE` does this transactionally.
