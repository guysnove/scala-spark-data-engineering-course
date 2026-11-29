# Chapter 14 — Exercises

Work in `code/claims-warehouse`. First run `sbt "runMain dw.MakeSource"`, then the warehouse in order:
1. `ClaimsWarehouse dims`
2. `ClaimsWarehouse scd`
3. `ClaimsWarehouse facts`
4. `ClaimsWarehouse marts`

Solutions are in `code/solutions` (run `sbt "runMain solutions.<Name>"`) and in `solutions.md`.

## Guided 1 — Normalise an extract (done together: `dw.Normalization`)
1. Measure how many times each member fact is repeated.
2. Find the member whose region has two spellings.
3. Decompose the extract into 3NF tables.
4. Join them back and check that the row count and the total paid are unchanged.

## Guided 2 — Type 2, by hand (done together: `dw.ScdDemo`)
Apply, in order:
1. a Type 1 name fix;
2. a Type 2 plan change;
3. a "change" to the value the member already has (a no-op);
4. a re-run of the same changes.

Finally, look up the version that was current on two different dates.

## Guided 3 — History in the star (done together: `ClaimsWarehouse report`)
Compare the 2025 paid amounts by plan two ways:
- as the plan was at the time of the claim (the Type 2 key);
- by each member's current plan.

Why does GOLD gain, and BRONZE and SILVER lose?

## Guided 4 — Top procedure categories
In 2026, find the top 2 procedure categories by paid amount in each region. Use the star schema, `rank()` and `QUALIFY`.

## Independent A — Payment lag
From `dw.fact_claim_lifecycle`:
1. By specialty, find the average days to adjudicate and to pay, and the 90th percentile of days to pay.
2. For claims not yet paid on 31 Oct 2026, count them by status and by age band (days since submission).

## Independent B — Rolling PMPM
For one region, compute PMPM by month and a 3-month rolling PMPM. Use a `RANGE` frame over a month index. Compute the rolling value as sum(paid) ÷ sum(member_months), not as an average of the monthly PMPMs.

## Independent C — A mart for one team
Create `mart_quality.preventive_rate`: by year and region, the share of enrolled members with at least one claim in the Preventive category.
- Define the denominator: who counts as enrolled?
- Define the numerator: who counts as having a preventive claim?
