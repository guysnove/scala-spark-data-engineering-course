# Chapter 29 Solutions

The code is in `code/solutions/src`; `code/solutions/run.sh` runs it against a copy of the project (the project isn't changed).
Result (6 Dec 2026, local Spark 4.1.0): **4 tests, all passing.**

## A · A plausibility rule: `solutions.Plausibility`
`flag(validated)` adds `amount above maximum` to `issues` when `amount > 100000`, after `Transform.validate`, so every other rule is unchanged.
On the real incident file (300,000 rows), **181,065 rows (60.4%) are quarantined**, of which 179,259 are for this rule.
`quarantine_rate` would then be CRITICAL (above 5%), and silver wouldn't change. Not every cents amount is above $100,000: an action like this narrows the gap, and the format contract closes it.

## B · A fair baseline: `solutions.FairBaseline`
The run id gives the kind: `-load` means daily, otherwise 3-day. Only the same kind counts in the baseline.
The real day-5 load (55.0 s), against the one earlier daily load (56.3 s), is **OK**. Against the warm 3-day runs (29.6 s and 25.9 s), it was a WARNING.

## C · No default day: `solutions.DayArg`
The day must match `\d{4}-\d{2}-\d{2}` and parse as a date, otherwise an `IllegalArgumentException` is thrown before `SparkSession` is created.
`--day=`, `--day=2026-13-01` and a missing `--day` all fail. In `databricks.yml`, set `- {name: day, default: ""}`.
