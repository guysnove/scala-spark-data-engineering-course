# Chapter 16 — Solutions

These are real runs from 29 Nov 2026. The full logs are in `verification/`.

## Guided 1–3 (done together)
See the video and `verification/chapter_runs.log`, sections `profile`, `duplicates`, `p_*` and `r_*`.

## Guided 4 — `NewRule.scala`
```
|billed_plausible       |accuracy    |warn    |213   |1.065     |
... (the other rules unchanged)
valid rows: 19735 (a warn rule flags rows but does not reject them)
```
The rule is added as data, with `base.copy(rules = base.rules :+ RowRule(...))`. The framework itself is unchanged. In practice you would add it to the contract file as a minor version (1.1). It is compatible because it is a new warning, not a stricter error.

## Independent A — `LateBatch.scala`
```
fresh: hours_since_latest(received_at) = 102.0 hours -> FAIL (limit 72)
```
Every row is still valid. Timeliness is a property of the batch.

## Independent B — `ProbableDuplicates.scala`
```
2026-11-01: 0 probable re-sent claims, rate 0.0000 -> PASS
2026-11-02: 51 probable re-sent claims, rate 0.0025 -> FAIL
```
A match is "probable" because two identical consultations on the same day are possible. Flag them for review; never delete them automatically.

## Independent C — `Scorecard.scala`
```
|validity    |99.22   |91.89   |
|integrity   |99.42   |93.98   |
|consistency |99.65   |96.24   |
|completeness|99.81   |98.12   |
|accuracy    |99.86   |98.88   |
batch 2026-11-01: 2 PASS, 4 WARN, 0 FAIL;  batch 2026-11-02: 2 PASS, 0 WARN, 4 FAIL
```
Score = 100 − the sum of the failure percentages of that dimension's rules. There is no standard formula, so document yours. A malformed diagnosis code counts in two dimensions: validity (format) and integrity (existence).
