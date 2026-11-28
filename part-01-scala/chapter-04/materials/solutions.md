# Chapter 4 — Solutions

All outputs below come from running the solutions on the course machine (Linux · Java 21 · sbt 1.13.1 · Scala 2.13.18), 28 November 2026. Code: `code/solutions` and `code/solutions-bank`. Full logs: `verification/`.

## Guided 1 — `Loan.scala` (`sbt "runMain LoanDemo"`)
```
month 1: repaid £200 (true), owed £  805.00
month 2: repaid £200 (true), owed £  609.03
month 3: repaid £200 (true), owed £  412.08
repay £5000? false
Loan(Amara Okafor, owed £412.08)
Refused: requirement failed: principal must be positive, got 0
```
Check month 2: 805.00 × 0.06 / 12 = 4.025 → 4.03; 805.00 + 4.03 − 200 = 609.03.

## Guided 2 — `Notifications.scala`
```
email  Email to amara@example.com: Your statement is ready
sms    SMS to 07700 900123: Payment of £49.99 declined
sms    SMS (2 parts) to 07700 900456
push   Push to device-42: Salary received
```
With the `Push` case deleted from `channel`, `sbt compile` printed (real):
```
[warn] …/Notifications.scala:8:42: match may not be exhaustive.
[warn] It would fail on the following input: Push(_, _)
```
The guarded SMS case must come **before** the general SMS case.

## Guided 3 — `WeekendCashLimit` (`sbt "run weekend"` in `code/solutions-bank`)
The only withdrawal at the weekend is NW-1002's £100 at Bristol ATM on 2026-11-08: `REJECTED: weekend cash limit (50.00)`. Amara's savings therefore end at **£3,500.00** instead of £3,400.00; all other balances are unchanged.

## Guided 4 — `FeeComposition.scala`
```
FlatFee                    on £   50: fee £  1.00
FlatFee                    on £ 5000: fee £  1.00
PercentFee                 on £   50: fee £  0.50
PercentFee                 on £ 5000: fee £ 50.00
CappedFee(PercentFee, 10)  on £   50: fee £  0.50
CappedFee(PercentFee, 10)  on £ 5000: fee £ 10.00
Premium Saver: interest on £8000 = £26.67, fee on £5000 = £10.00
```
A real bug found while verifying: the first version printed `fee £ 10` because `min` returned the cap `BigDecimal(10)`, which has no decimal places. The fix: `.setScale(2)` on the result.

## Independent A — `CurrencyMoney.scala`
```
£10.50 plus £2.25 = Some(£12.75)
£10.50 plus €5.00 = None
Refused: requirement failed: cannot add EUR to GBP
```

## Independent B — `Refund` (`sbt "run refund"`, data `transactions-refund.csv`, one extra line `2026-11-13,NW-2001,REFUND,20.00,2026-11-04`)
The compiler flagged the ledger's `tx match` and `describe`. It did **not** flag `OverdraftLimit.check`, because that match ends with a catch-all (`case t if …`), and a catch-all makes any match "exhaustive". Without an explicit `case _: Refund => Accepted`, a refund would be checked as if it were a debit. Lesson: a catch-all switches off the compiler's help, so search for rules by hand too. Result: Ben ends at **£−55.00** (−75 + 20); no fee.

## Independent C — statements (printed by every run of `code/solutions-bank`)
```
Statement NW-2001 · Ben Hughes
  opening                                              £    40.00
  2026-11-02 deposit: student loan              320.00 £   360.00
  2026-11-04 payment: TRAVEL                   -420.00 £   -60.00
  2026-11-04 overdraft fee                      -15.00 £   -75.00
  2026-11-13 refund of 2026-11-04                20.00 £   -55.00
  closing                                              £   -55.00
```
(from the refund run). Transfers in are noted on the target account as `transfer from NW-1001`.
