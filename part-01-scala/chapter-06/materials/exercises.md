# Chapter 6 — Exercises

Predict before you run. Solutions are in `solutions.md` — try first.

## Guided 1 — A safe currency converter
1. `sealed trait FxError` with `UnknownCurrency(code)` and `BadAmount(text)`.
2. `rate(code): Either[FxError, BigDecimal]` from `Map("GBP" -> 1, "EUR" -> 0.86, "USD" -> 0.79)` (value of one unit in pounds).
3. `convert(amountText, from, to): Either[FxError, BigDecimal]` with a for-comprehension, rounded to 2 places.
4. Try `("100", EUR, GBP)`, `("100", GBP, USD)`, `("abc", EUR, GBP)`, `("50", JPY, GBP)`; print each with `fold`.

## Guided 2 — A generic Result summary
`def summarise[E, A](results: List[Either[E, A]]): (Int, Int, List[E])` returning (successes, failures, the first three errors). Use `partitionMap`. Call it on `List(Right(1), Left("x"), Right(2))` and on a list of your converter's amount validations.

## Guided 3 — Futures with a time limit
`fetch(name, millis): Future[String]`. Start Cardiff (300 ms), Bristol (500 ms) and Swansea (2000 ms) together. Wait at most one second for each, one after another, with `Try(Await.result(f, 1.second))`; print "timed out" for the slow one. Predict the total time first: 1 s, about 1.5 s, or 2.8 s?

## Guided 4 — A new error type for the project
In `async-ingestion`, add `LargeAmount(file, line, amount)` for amounts over £5,000. Let the compiler show you where to update; describe it; add a check in `Validate.line`. Append `SWA-0018,2026-11-25,NW-4001,PAYMENT,7500.00` to the Swansea file. Check that exactly that line is rejected.

## Independent A — Retry
`def retry[A](times: Int)(op: () => Future[A]): Future[A]` — retry a failing Future up to `times` attempts in total. Test with an operation that fails twice and then succeeds, and with too few attempts.

## Independent B — A Validator type class
`trait Validator[A] { def validate(a: A): List[String] }`, instances for `Customer(id, name, email)` and `Account(number, opening)`, and `def validateAll[A: Validator](xs: List[A]): List[String]`.

## Independent C — Thread-safe counting
Count transactions per account from four Futures at once: first by updating one shared `mutable.Map` (observe the result), then with each Future building its own Map and merging at the end. Compare both with the expected counts.
