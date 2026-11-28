# Chapter 5 — Solutions

All outputs below come from running the solutions on the course machine (Linux · Java 21 · sbt 1.13.1 · Scala 2.13.18), 28 November 2026. Code: `code/solutions` and `code/solutions-analytics`. Full log: `verification/solutions_run.log`.

## Guided 1 — `Warmup.scala`
```
distinct: HashSet(49.99, 610.0, 180.0, 1240.0, 72.4) (5 of 6)
largest first: List(1240.0, 610.0, 180.0, 72.4, 49.99, 49.99)
TRAVEL budget 150; CASH budget 0
Amara    1517.50
Ben       547.85
Chloe   11042.48
```
The Set's order is not the List's: sets have no order.

## Guided 2 — `NoLoops.scala`
Both `LoopVersion` and `NoLoops` print:
```
deposits 1925.00, payments 2, largest withdrawal 300.00
balances List(250.00, 2100.00, 1800.00, 560.00, 510.00, 585.00, 512.60)
```
`maxOption.getOrElse(BigDecimal(0))` handles "no withdrawals at all"; `max` alone would throw on an empty list.

## Guided 3 — `averageByCategory` (`code/solutions-analytics`, `sbt run`)
```
  CASH           £    133.33
  EATING_OUT     £    204.16
  GROCERIES      £    112.08
  RENT           £  1,445.00
  SUBSCRIPTIONS  £    139.78
  UTILITIES      £    180.91
```
Check: CASH = (100 + 200 + 100) / 3 = 133.33.

## Guided 4 — `CleanPipeline.scala`
```
clean:  List(EATING_OUT, GROCERIES, RENT, TRAVEL, PET FOOD)
clean2: List(EATING_OUT, GROCERIES, RENT, TRAVEL, PET_FOOD)
```
`cleanCategory2 = cleanCategory andThen underscores` — the earlier functions are untouched.

## Independent A — budget alerts
```
  2026-09 EATING_OUT     over by £     90.44
  2026-10 CASH           over by £     50.00
  2026-10 EATING_OUT     over by £    126.19
  2026-10 SUBSCRIPTIONS  over by £    148.79
  2026-11 GROCERIES      over by £     24.16
  2026-11 SUBSCRIPTIONS  over by £    201.35
```
`groupMapReduce` by the pair (month, category); `budgets.get(cat).filter(spent > _)` is None both for "no budget" and "within budget", so `flatMap` drops both.

## Independent B — merchant words
```
  employer     6
  harbour      6
  lettings     6
  atm          3
  finance      3
```
Note: the count includes deposit merchants (Employer, Student Finance), because it runs over all transactions.

## Independent C — `MeasureContains.scala` (round 2; real timings, yours will differ)
```
n =    1000   List      8.60 ms   Vector     18.15 ms   Set   0.37 ms
n =   10000   List    319.70 ms   Vector    176.36 ms   Set   0.41 ms
n =  100000   List   5497.59 ms   Vector   4051.05 ms   Set   5.06 ms
```
List and Vector times grow with the size (×10 elements → roughly ×10 to ×35 time here, as memory caches stop helping); the Set stays near-constant until the largest size, where it rises a little but remains about 1,000× faster.
