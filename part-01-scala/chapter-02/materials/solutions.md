# Chapter 2 — Solutions

Every output below was produced by running the solution on the course machine (Linux · OpenJDK 21.0.12 · sbt 1.13.1 · Scala 2.13.18) on 28 November 2026. Solution code: `code/solutions/`. Full log: `verification/solutions_run.log`.

## Guided 1
There is nothing to compare: if `sbt run` prints your message and `[success]`, it works. With `~run`, sbt waits after each run and reruns the program as soon as you save a source file.

## Guided 2 — `code/solutions/guided-2/src/main/scala/Limits.scala`
```
seconds per year:          31536000
millis per year (Int):     1471228928
millis per year (Long):    31536000000
Int.MaxValue for comparison: 2147483647
```
31,536,000,000 is larger than `Int.MaxValue` (2,147,483,647), so the Int calculation overflows silently and gives a believable but wrong number. Writing `1000L` makes the first number a `Long`; Scala then does every following multiplication in `Long`, so one `L` is enough. Metals shows `Int` for the first two values and `Long` for the third.

## Guided 3 — `code/solutions/guided-3/src/main/scala/CleanLine.scala`
```
pieces: 3
order id: [ORD-2026-000417]
city:     [London]
quantity + 1 = 4
ORD-2026-000417   |London    |  3|
```

## Guided 4 — `code/solutions/guided-4/src/main/scala/Payroll.scala`
By hand: (906.50 − 500.00) × 0.02 = 406.50 × 0.02 = **8.13**. Net pay falls from 727.87 to 719.74; the total from 767.27 to 759.14.
```
Training levy (2% above £500)   -£      8.13
Net pay                          £    719.74
TOTAL PAYMENT                    £    759.14
```
Ben's week: gross 283.50 is below £500, so the levy is 0.00; the meals line now prints `0.00` (thanks to `setScale(2, RoundingMode.HALF_UP)`), and the total is unchanged at 260.62.

## Independent A — `code/solutions/independent-a/src/main/scala/Invoice.scala`
Input: `Coffee beans 1kg`, `3`, `14.99`, `10`
```
Coffee beans 1kg x 3 @ £14.99 £     44.97
Discount 10%                -£      4.50
Subtotal                     £     40.47
VAT 20%                      £      8.09
TOTAL                        £     48.56
```
Check: 3 × 14.99 = 44.97; 10% = 4.497 → 4.50; 44.97 − 4.50 = 40.47; 20% = 8.094 → 8.09; total 48.56.

## Independent B — `code/solutions/independent-b/src/main/scala/TimeSheet.scala`
```
Amara on 2026-11-23: 510 minutes
Hours worked: 8.50
That is 8 h 30 min
```
08:45 is 525 minutes after midnight, 17:15 is 1,035; the difference is 510. `510 / 60.0` = 8.5 (a Double, because of `60.0`); `510 / 60` = 8 and `510 % 60` = 30 (Int division and remainder).
