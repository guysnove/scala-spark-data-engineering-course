# Chapter 16 — Exercises

Work in `code/data-quality`, after running `MakeClaims` and the pipeline for all three batches.

Solutions are in `code/solutions` and in `solutions.md`. Run them with `cd solutions; sbt "runMain solutions.<Name>"`; the solutions project reads `../data-quality`.

## Guided 1 — Profile a batch (done together: `dq.Profile`)
Profile batch 2: nulls, distinct values, minimum and maximum, frequencies and formats. Explain why the text minimum and maximum of `billed` are misleading.

## Guided 2 — Validate and quarantine (done together: `dq.Validator`, `dq.Duplicates`)
Generate the rules from the contract. For each row, collect the names of every failed rule. Split the rows into valid and quarantine, then reconcile.

## Guided 3 — Gate and alert (done together: `dq.QualityPipeline`)
Run the three batches: one published with warnings, one held at the gate, one rejected by the contract. Read the report and the alert files.

## Guided 4 — Add a rule as data
Add `billed_plausible` (`billed <= 2000`, accuracy, warn) to the contract. Validate batch 1 again. How many rows does the new rule flag? Did the number of valid rows change?

## Independent A — A late batch
Move batch 1's `service_date` and `received_at` back by 4 days. Show that the `fresh` check fails, with a limit of 72 hours.

## Independent B — Re-sent claims
Write a dataset check for probable duplicates across keys. Match on the same member, provider, service date, diagnosis and billed amount. Use warn above 0 and fail above 0.001. Run it on batches 1 and 2.

## Independent C — A scorecard
From `dq.rule_metrics` and `dq.check_results`, produce:
- a score per dimension per batch;
- the PASS, WARN and FAIL counts per batch.

Explain how your score is calculated.
