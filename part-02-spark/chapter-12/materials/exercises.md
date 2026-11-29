# Chapter 12 — Exercises

Work in `code/spark-transform`. First run `sbt "runMain claims.MakeClaims"`, which creates `data/` (system A as CSV, system B as JSON, members and providers). Solutions are in `code/solutions` (run `sbt "runMain solutions.<Name>"`) and in `solutions.md`.

## Guided 1 — Clean and cast (done together: `claims.ColumnFunctions`)
Read four of system A's claims as raw strings. Then:
- normalise the status with `upper`;
- turn the `$1,234.50` amounts into decimals with `regexp_replace` and `try_cast`;
- split the diagnosis codes into an array;
- parse the dates with an explicit pattern.

Finally, try a plain `cast` of `"4.2"` to INT and explain the error.

## Guided 2 — Six joins (done together: `claims.Joins`)
Use four claims and three members. Predict the rows each join returns, then check:
- inner, left, right and full;
- left_semi and left_anti.

Then reproduce the two traps: a duplicate key on the right side, and a null key.

## Guided 3 — The latest record (done together: `claims.Windows`, `claims.Transforms.latestValid`)
Keep one row per claim with `row_number()` over `(claim_id ORDER BY version DESC, updated_at DESC)`. Then answer:
- why must exact duplicates be removed first?
- why must validation come before choosing the latest record?

## Guided 4 — Top providers per specialty
Using the current claims, total the PAID amount per provider, join the providers, and keep the top 3 in each specialty with `dense_rank`.

## Independent A — Big changes
With `lag`, find the claim versions whose amount changed by more than 50% from the previous version of the same claim. How many are there, and what do they have in common?

## Independent B — Member months
Per member and service month, compute the total of current, non-VOID claims. Add:
- a running total for the year;
- the change from the previous month (with `lag`).

## Independent C — Replace a UDF
Group statuses into OPEN (SUBMITTED, ADJUDICATED) and CLOSED (PAID, VOID) two ways:
- with a UDF;
- with built-ins: a `typedLit` map and `element_at`.

Check that both give the same result, and time both, twice.
