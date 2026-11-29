# Chapter 20 — Solutions

These are real runs from 29 Nov 2026. The full output is in `verification/solutions_run.log`.

## Guided 1–3 (done together)
See the video and `verification/chapter_runs.log`.

## Guided 4 — `solutions/MaskPii.scala` and `conf/masked.json`
`MaskPii` replaces each listed column with `sha2(concat(salt, column), 256)`:
- The same customer always gets the same hash, so the column can still be joined on.
- The hash cannot be read back.
- The salt comes from `${secret:…}`. For brevity the demo reuses `DB_PASSWORD`; in practice, use a dedicated secret.

The run read 2,100 rows, wrote 2,100, and reconciled. The framework did not change.

> The video and logs show the run's counts. The masked values themselves were not displayed.

## Independent A — `conf/agents.json`
Configuration only: a csv source, a 4-column mapping, one rule and a merge target.

Run: 5 read, 2 quarantined, 3 inserted.
- A003 (commission 45) breaks the range rule.
- A005 ("n/a") becomes null under `try_cast`. A null commission fails the rule too, because the framework treats a rule that is not true as failed.

## Independent B — `solutions/LogReport.scala`
`spark.read.json("../framework/logs")` found 57 events from 10 runs. The report groups them by dataset and stage, then lists the failures.

There was one failure: the day-3 JDBC connection error. The URL is redacted, as the framework logs it.

## Independent C — `solutions/QuarantineReport.scala`
- **agents:** 2 rows, both `commission_range`.
- **payments:** 52 rows from 4 runs: valid_date 19, amount_positive 17, policy_known 16.
  - Some rows appear twice. Reprocessing 2 Nov re-read the 2 Nov and 3 Nov files, and their bad rows were quarantined again under the new run id.
  - Group or filter by `_run_id` to tell the copies apart. ADR 0003 records this cost.
