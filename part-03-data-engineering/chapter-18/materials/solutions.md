# Chapter 18 — Solutions

These are real runs from 29 Nov 2026. The full logs are in `verification/`.

## Guided 1–3 (done together)
See the video and `verification/chapter_runs.log`, sections `snapdiff` and `p_*`.

## Guided 4 — `PointInTime.scala`
```
as of 2026-11-01 23:59:59: history 20,000 claims, snapshot 20,000; differences 0 / 0
as of 2026-11-02 23:59:59: history 21,897 claims, snapshot 21,897; differences 0 / 0
as of 2026-11-03 23:59:59: history 23,786 claims, snapshot 23,786; differences 0 / 0
as of 2026-11-04 23:59:59: history 25,668 claims, snapshot 25,668; differences 0 / 0
as of 2026-11-05 23:59:59: history 27,548 claims, snapshot 27,548; differences 0 / 0
```
On 2 and 3 Nov the current table did not match the source (late events). After correction, history reproduces those days exactly.

## Independent A — `OrderMatters.scala`
```
claims seen in the 3 and 4 Nov files: 14,303; status differs between 'last in file' and 'highest lsn': 1,615
```
Two causes:
- late events, delivered after newer ones;
- Spark doesn't read files in the order you list them: it packs files into partitions largely by size.

Position in the input is not an order. The lsn is.

## Independent B — `StatusDurations.scala`
```
DENIED  1,299 claims  3.0 days      PAID  4,869 claims  3.0 days
28,000 claims, 51,222 versions, 1.83 versions per claim
```
The simulation moves a claim at most one step a day, so the durations are artificially regular.

## Independent C — `ReprocessDay.scala`
```
before: [28000,51222,28779327.59]
… late 7636 … current: skipped 7636 … history: inserted 0, updated 0 …
after:  [28000,51222,28779327.59]  -> unchanged
```
The reconciliation printed inside the re-run compares silver (now at 5 Nov) with the 2 Nov snapshot, so DIFFERENT is expected.

The first attempt at the solutions did not compile: `desc(Column)` in `OrderMatters`. It was fixed (`col(...).desc`) and all four solutions were re-run. `OrderMatters` was then changed to read the 3 and 4 Nov files: on 1 and 2 Nov the two methods happened to agree (0 differences). Both outcomes are in the verification README.
