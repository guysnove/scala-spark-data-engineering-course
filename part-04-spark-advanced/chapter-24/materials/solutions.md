# Chapter 24 — Solutions

Real runs, 29 Nov 2026. Full output: `verification/solutions_run.log`.

## Independent A — `solutions/LateData.scala`
| Watermark | In closed windows | Dropped as too late | Peak state rows |
|---|---|---|---|
| 1 minute | 17,840 | 121 | 2,902 |
| 10 minutes | 12,051 | 0 | 13,224 |
Shorter: faster and cheaper, loses late events; longer: complete, later, more state. (17,963 unique valid transactions in total.)

## Independent B — `solutions/Idempotency.scala`
Append: 10 rows → 20 rows (10 distinct). MERGE: 10 rows → 10 rows. A replayed batch duplicates an append sink; a keyed MERGE is unaffected.

## Independent C — `solutions/StateGrowth.scala`
`dropDuplicates`: 2,902 → 5,833 → … → 17,963 (every id, forever). `dropDuplicatesWithinWatermark`: grows to 13,224, then shrinks to 13,161 and 10,598 as ids pass the watermark.
