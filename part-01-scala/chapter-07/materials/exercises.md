# Chapter 7 — Exercises

Work in `code/txn-processor`. Solutions are in `code/solutions-txn` and `solutions.md` — try first.

## Guided 1 — A new rule, test first
Requirement: cash withdrawals above £300 are rejected; the limit is configurable (`processor.rules.max-cash-withdrawal`).
1. In `RulesSpec`, write the boundary test first: £300.00 passes, £300.01 is rejected. Run it: it must fail to compile or fail.
2. Add `CashLimit(amount, limit)` to `Violation`, `maxCashWithdrawal` to `RuleSettings`, the rule to `Rules.all`, the setting to `application.conf` and `AppConfig`.
3. `sbt test`, then `sbt app/run`: which transactions are now rejected?

## Guided 2 — Configuration overrides
1. `sbt app/assembly`.
2. Run with `TXN_OUTPUT_DIR=/tmp/txn-out`; find the reports.
3. Run with `-Dprocessor.rules.overdraft-fee=10.00`; what changes in `summary.txt`?
4. Copy `application.conf`, misspell a key, run with `-Dconfig.file=<your copy>` and read the start-up error.

## Guided 3 — A test double for a new port
Add `trait Notifier { def notify(subject: String, body: String): Try[Unit] }`. The pipeline calls it when the result is not `Completed`. Production: `LogNotifier` (an ERROR log line). Tests: `RecordingNotifier`. Prove that a strict limit sends exactly one notification, and a normal run sends none.

## Guided 4 — Git and GitHub, for real
Create a repository on your own GitHub account and push the project. Branch `feature/cash-limit`, commit Guided 1 in small steps, push, open a pull request, let `.github/workflows/ci.yml` run, review it with `docs/CODE_REVIEW.md`, and merge.

## Independent A — A monthly comparison
A pure function in `core` comparing spending by category with the previous month's `accepted.csv` (if present); tested; a missing file is a note, not a failure.

## Independent B — A performance guard
A ScalaTest that builds 200,000 transactions in memory and fails if `Processor.run` takes longer than 5 seconds. Break performance on purpose (e.g. `:+` instead of `::` in the fold) and watch it fail.

## Independent C — A JSON summary
Write `summary.json` too, with a JSON library (e.g. `"com.lihaoyi" %% "ujson"`). Add the dependency, inspect `app/dependencyTree`, and test the output with the recording sink.
