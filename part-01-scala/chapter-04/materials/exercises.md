# Chapter 4 — Exercises

Predict before you run. Solutions are in `solutions.md` — try first.

## Guided 1 — A Loan class with encapsulation (`code/oop-basics`)
Create `Loan.scala` with `class Loan(val borrower: String, principal: BigDecimal, val annualRate: BigDecimal)`.
1. Check with `require`: principal > 0, and 0 ≤ annualRate < 1.
2. Keep the outstanding amount in a `private var`; expose it read-only as `def owed`.
3. `def monthEnd(): Unit` adds one month's interest (`annualRate / 12`, rounded to pence, HALF_UP).
4. `def repay(amount: BigDecimal): Boolean` refuses amounts ≤ 0 or more than is owed.
5. In `main`: £1,000 at 6%; three months of (month end, then repay £200). Print the amount owed each month. Then try to repay £5,000 and to create a loan of £0.

## Guided 2 — Shapes of a notification (sealed trait)
`sealed trait Notification` with `Email(to, subject)`, `Sms(number, text)`, `Push(deviceId, title)`.
1. `def channel(n: Notification): String` → "email", "sms" or "push", using `match`.
2. `def preview(n: Notification): String`. Use a guard: an SMS longer than 160 characters previews as `SMS (2 parts) to <number>`.
3. Delete one case from `channel` and compile. Read the warning, then put the case back.

## Guided 3 — A new rule for the bank (`code/bank-system`)
Write `WeekendCashLimit(limit: BigDecimal, weekendDates: List[String])`: withdrawals above the limit on 2026-11-07 or 2026-11-08 are rejected with "weekend cash limit (…)". Add one line to the rules list, with a limit of £50. Predict which transaction is rejected now, and how the final balances change.

## Guided 4 — Compose a fee policy
Using `FeePolicy`, `FlatFee` and `PercentFee` from `Traits.scala`:
1. Write `case class CappedFee(inner: FeePolicy, cap: BigDecimal) extends FeePolicy`. It returns the inner fee, but never more than the cap.
2. Print the fee on £50 and £5,000 for FlatFee, PercentFee and `CappedFee(PercentFee, 10)`.
3. Give a product a fee policy as well as an interest policy. Notice that no new subclass was needed.

## Independent A — Money with a currency
Give Money a currency (GBP, EUR, as a sealed trait). Adding amounts in different currencies must be impossible by accident: offer `plus` returning an `Option`, and a strict version that fails with a clear message.

## Independent B — A refund transaction
Add `Refund(date, account, amount, originalDate)` to the bank project and a `REFUND` line to a copy of the data. Let the compiler show you where to update. A refund adds money, and must never trigger the overdraft fee or be rejected for the overdraft limit. **Careful:** check every rule too. Does the compiler find all of them?

## Independent C — A monthly statement
Add `StatementLine` and `Statement(account, customer, opening, lines, closing)` case classes. Record every accepted transaction and fee, with the balance after it. Print one statement per account at the end of the run.
