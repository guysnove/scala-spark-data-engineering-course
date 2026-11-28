# Chapter 6 — Solutions

All outputs below come from running the solutions on the course machine (Linux · Java 21 · sbt 1.13.1 · Scala 2.13.18), 28 November 2026. Code: `code/solutions`, `code/solutions-ingestion`. Full log: `verification/solutions_run.log`.

## Guided 1 — `FxConverter.scala`
```
100 EUR -> GBP: 86.00 GBP
100 GBP -> USD: 126.58 USD
abc EUR -> GBP: ERROR BadAmount(abc)
50 JPY -> GBP: ERROR UnknownCurrency(JPY)
```
Check: 100 × 1 / 0.79 = 126.58.

## Guided 2 — `Summarise.scala`
```
(2,1,List(x))
(2,4,List(BadAmount(abc), BadAmount(-5), BadAmount()))
```

## Guided 3 — `TimeLimits.scala`
```
Cardiff ok
Bristol ok
Swansea timed out
total 1732 ms
```
Not 1 s and not 2.8 s: the Futures run in parallel, but the program waits for them one after another. Cardiff and Bristol are done by about 0.5 s; the one-second wait for Swansea then starts at about 0.5 s and expires at about 1.5 s; the rest is start-up overhead (the exact figure varies).

## Guided 4 — `LargeAmount` (`code/solutions-ingestion`, `sbt run`)
`branch-swansea.csv:18: £7500.00 is above the £5,000 limit` appears; Errors (9); Swansea 17 lines, 14 accepted, 3 rejected; accepted total still 53 (the new line is the one rejected).

## Independent A — `Retry.scala`
```
  failed (attempt 1 failed); 4 attempts left
  failed (attempt 2 failed); 3 attempts left
succeeded on attempt 3
  failed (attempt 1 failed); 1 attempts left
gave up: attempt 2 failed
```
`recoverWith` (not `recover`) because the fallback is itself a Future.

## Independent B — `ValidatorTC.scala`
```
List(C002: empty name, C002: bad email 'ben.example.com')
List(bad account number 'NW-12', NW-12: negative opening)
```
`[A: Validator]` is shorthand for an implicit `Validator[A]` parameter; `implicitly[Validator[A]]` fetches it.

## Independent C — `CountingSafely.scala` (the shared-Map numbers differ every run)
```
shared mutable Map:  List((NW-1001,227070), (NW-2001,188383), (NW-3001,222711))  (finished: true)
no shared state:     List((NW-1001,266666), (NW-2001,266667), (NW-3001,266667))
expected:            List((NW-1001,266666), (NW-2001,266667), (NW-3001,266667))
```
The shared mutable Map lost about 160,000 updates silently. A mutable `HashMap` updated from several threads can also be corrupted or throw; never share one.
