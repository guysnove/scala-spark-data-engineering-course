# Chapter 3 — Solutions

All outputs below come from running the solutions on the course machine (Linux · Java 21 · sbt 1.13.1 · Scala 2.13.18), 28 November 2026. Code: `code/solutions` and `code/solutions-bank`. Full log: `verification/solutions_run.log`.

## Guided 1 — `FeeSchedule.scala`
```
DEPOSIT        500 -> fee  0.00
WITHDRAWAL      40 -> fee  1.00
WITHDRAWAL     300 -> fee  2.50
PAYMENT         12 -> fee  0.20
PAYMENT        800 -> fee  4.00
REFUND          10 -> fee  0.00
```
The two WITHDRAWAL cases rely on order: the guarded case (`if amount < 100`) must come before the unguarded one. REFUND falls to `case _`.

## Guided 2 — `SavingsPlan.scala`
The balance first reaches £5,000 in **month 17** (£5,309.19; month 16 ends at £4,984.27). After 24 months: **£7,629.60**. `while` fits "until something becomes true"; `for` fits "a known number of times".

## Guided 3 — `PayrollFunctions.scala`
With the input `forty` for hours, the program asks again; with 46 it continues:
`Amara Okafor: gross £906.50, tax £133.30, pension £45.33, net £727.87, expenses £39.40, total £767.27` — identical to Chapter 2, so the refactoring kept the behaviour.

## Guided 4, Independent A and C — `code/solutions-bank`
With `max.payment = 1000.00`, the rent (1,240.00) is rejected: "payment above 1000.00". The account therefore never goes overdrawn: the train tickets and the energy bill are both accepted, no fee is charged, and the closing balance is **£8,437.60** (6 accepted, 7 rejected). Check: 250 + 1850 − 72.40 − 300 − 610 − 180 + 7500 = 8,437.60.

With `data/transactions-shuffled.csv` (the rent moved before the 3 November lines), the lines dated 2026-11-03, -04 and -05 that now come after 2026-11-06 are rejected as "out of date order". The rules table printed at the start (independent C) lists all eight settings; removing one stops the program; the message now names the file actually used, e.g. `rules-broken.conf has no setting 'overdraft.fee'` (a `var rulesFile` records the path; Chapter 4 shows a cleaner design).

## Independent B — `Thousands.scala`
```
         0 -> 0
       999 -> 999
      1000 -> 1,000
   1234567 -> 1,234,567
   1000000 -> 1,000,000
    -45020 -> -45,020
```
Base case: below 1,000 there's no separator. Recursive case: format `n / 1000`, then a comma, then the last three digits **with leading zeros** (`%03d`) — without them, 1,000,000 would print as `1,0,0`.
