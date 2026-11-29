# Chapter 22 — Solutions

Real runs, 29 Nov 2026. Full output: `verification/solutions_run.log`.

## Independent A — `solutions/Ablation.scala`
| Step (cumulative) | Median | Shuffle | GC |
|---|---|---|---|
| 0 inefficient | 22.6 s | 157.5 MB | 2.6 s |
| 1 + DataFrame instead of RDD round trip | 15.4 s | 147.0 MB | 1.6 s |
| 2 + built-ins instead of UDFs | 11.7 s | 147.0 MB | 1.1 s |
| 3 + AQE and broadcast on | 5.7 s | 0.1 MB | 0.7 s |
| 4 + no cache of a once-used result | 2.0 s | 0.1 MB | 0.2 s |
| 5 + no global sort | 1.8 s | 0.1 MB | 0.1 s |

All six outputs identical. This run's baseline (22.6 s) differs from the project run's (28.7 s): compare only within one benchmark.

## Independent B — `solutions/StatsBroadcast.scala`
- No statistics, CBO off: filtered side estimated at 231.7 MB (file size) → SortMergeJoin, 8.2 s, 47.2 MB shuffled.
- After `ANALYZE TABLE … FOR COLUMNS member_id, amount`, CBO on: estimated 736 rows (reality: 741) → BroadcastHashJoin, 3.2 s, nothing shuffled. Same answer.

## Independent C — `solutions/Serializers.scala`
| Serializer | Shuffle | Warm run | GC (warm) |
|---|---|---|---|
| Java | 131.8 MB | 15.3 s | 5.5 s |
| Kryo (registered) | 114.8 MB | 10.4 s | 4.1 s |

Kryo is smaller and faster; the larger lesson is that `groupByKey` of objects is the expensive pattern — a DataFrame aggregate pre-combines and avoids Java objects.
