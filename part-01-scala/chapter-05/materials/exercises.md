# Chapter 5 — Exercises

Predict before you run. Solutions are in `solutions.md` — try first.

## Guided 1 — Collections warm-up (`code/collections-fp`)
Create `Warmup.scala` with `val amounts = List(72.40, 1240.00, 49.99, 610.00, 180.00, 49.99)`.
1. Print the distinct amounts (a Set) and how many there are.
2. Print the amounts sorted from largest to smallest.
3. Make `Map("RENT" -> 1300, "GROCERIES" -> 250, "TRAVEL" -> 150)`. Print TRAVEL's budget and, with `getOrElse`, CASH's (0).
4. Zip `List("Amara", "Ben", "Chloe")` with `List(1517.50, 547.85, 11042.48)` and print each pair, aligned.

## Guided 2 — Replace the loops
`LoopVersion.scala` computes four results with vars and one loop: total deposits, number of payments, largest withdrawal, running balances. Write `NoLoops.scala` without any `var`:
- deposits: `filter` + `map` + `sum`;  payments: `count`;
- largest withdrawal: `filter` + `map` + `maxOption` (what if there were none?);
- balances: `scanLeft` from 250.00.
Run both: the output must be identical.

## Guided 3 — A new report (`code/transaction-analytics`)
Add `averageByCategory(txs): List[(String, BigDecimal)]` — the average payment per category, rounded to 2 places, sorted by category. Print it in a new section of `Main`. Check CASH by hand.

## Guided 4 — A cleaning pipeline
Write tiny `String => String` functions: trim; collapse repeated spaces; upper-case; map known aliases (`"EATING OUT" → "EATING_OUT"`, `"SHOPPING" → "GROCERIES"`). Compose them with `andThen` into `cleanCategory` and `map` it over `"  eating  out"`, `"Shopping"`, `"rent "`, `"Travel"`, `"pet   food"`. Then add a step that replaces spaces with underscores — without changing the other functions.

## Independent A — Budget alerts
Given `Map("EATING_OUT" -> 300, "SUBSCRIPTIONS" -> 200, "GROCERIES" -> 200, "CASH" -> 150)`, list every (month, category) whose spending exceeded its budget, with the amount over. Categories without a budget are ignored. No vars.

## Independent B — Word count, functionally
Count how often each word appears across all merchant names (lower-case, split on spaces). Print the 5 most common, ties broken alphabetically. Use `flatMap`, `groupMapReduce`, `sortBy`.

## Independent C — Measure it yourself
Time 10,000 `contains` checks on a List, a Vector and a Set of sizes 1,000, 10,000 and 100,000 (warm up first). Describe how each one's time grows as the size grows ×10.
