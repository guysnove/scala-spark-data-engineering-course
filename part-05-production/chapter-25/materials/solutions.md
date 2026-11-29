# Chapter 25 — Solutions

All solutions were run; the output is in `verification/solutions_run.log`. Try them without changing your copy:
```
cd code/solutions && bin/try-solutions.sh
```
It copies `claims-pipeline` to a temporary folder, adds `Transform.scala` (with the new rule) and `SolutionSpec.scala`, and runs `AmountLimitSpec`, `GoldPropertySpec` and the existing `ValidateSpec`. Recorded: 16 tests, all passed.

## A · A new rule, test-first
Tests (`AmountLimitSpec`): 100,000.01 → `amount over limit`; 100,000.00 → valid (the boundary); -1 → only `bad amount`; 99,999,999,999.00 → `bad amount` (too large for `DECIMAL(12,2)`, so parsing gives null — not a crash).
The rule, added to `Transform.validate`:
```scala
rule("amount over limit", col("amount") > lit(BigDecimal("100000.00"))),
```
Written first, the over-the-limit test fails (no issue reported); after the rule, all four pass, and the six existing `ValidateSpec` tests still pass.

## B · Properties of gold
`GoldPropertySpec`: for 6 seeds, 60 generated silver rows (5 members, 3 months, all statuses):
- `sum(claims)` in gold = number of silver rows;
- `sum(paid)` in gold = sum of `amount` for `PAID` rows in silver (both treated as 0 when null);
- exactly one gold row per (member_id, month).

## C · A debt register entry (example)
| id | debt | risk if left | trigger to fix | effort |
|----|------|--------------|----------------|--------|
| TD-7 | The 'as of' date defaults to the run's input; nothing checks it against the calendar | a mistyped date silently accepts future service dates | the first quarantine count that drops to zero unexpectedly | S: reject an as-of more than 1 day from today, with a test |
