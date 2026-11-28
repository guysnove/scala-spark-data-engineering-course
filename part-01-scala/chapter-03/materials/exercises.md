# Chapter 3 — Exercises

Work in small steps. Predict before you run. Solutions are in `solutions.md` — try first.

## Guided 1 — A fee schedule with match (`code/control-flow`)
Create `FeeSchedule.scala` with `def fee(kind: String, amount: BigDecimal): BigDecimal`:
- DEPOSIT → 0 · WITHDRAWAL → £1.00 if amount < 100, otherwise £2.50 · PAYMENT → 0.5% of the amount, at least £0.20 · anything else → 0.
Use `match` with guards and round to 2 places. Print the fee for: DEPOSIT 500, WITHDRAWAL 40, WITHDRAWAL 300, PAYMENT 12, PAYMENT 800, REFUND 10.

## Guided 2 — A savings plan with a loop
Start at £0. At the end of each month: add 0.5% interest on the balance (rounded to pence), then deposit £300.
1. With a `while` loop: after how many months does the balance reach £5,000? Print one line per month (month, interest, deposit, balance).
2. With a `for` loop over `1 to 24`: what is the balance after two years?

## Guided 3 — Refactor the payroll into functions
Copy Chapter 2's `Payroll.scala`. Extract `grossPay(rate, hours)`, `tax(gross)`, `pension(gross)`, `expenses(miles, meals)`. Read numbers with a validating function like `readHours` (ask again on bad input). Amara's week (18.50 · 46 · 32 · 31.40) must still total **£767.27**.

## Guided 4 — A new rule for the bank (`code/banking-rules`)
Add `max.payment = 1000.00` to `rules.conf`. Read it in `main`, pass it to `validate`, and reject a PAYMENT above it with a clear reason. Predict, then run: which transaction is rejected now, and how does the rest of the month change? Check the summary by hand.

## Independent A — Check the date order
The daily limit assumes the file is in date order. Reject any transaction dated before the previous one ("out of date order"). Make a shuffled copy of the transactions to test it. (Hint: dates in `yyyy-MM-dd` form compare correctly as text.)

## Independent B — Thousands separators, recursively
Write `def withCommas(n: Long): String` that formats 1234567 as `1,234,567`, using recursion and no library formatting of separators. Test 0, 999, 1000, 1000000 and a negative number.

## Independent C — A rules summary
At the start of a run, print every rule read from `rules.conf` in a tidy, aligned table. If a rule is missing, the program must stop with a clear message naming the rule **and the file actually used** (the video shows that the original message always says `rules.conf`).
