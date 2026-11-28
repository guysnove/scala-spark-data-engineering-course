# Chapter 7 — Solutions

Everything below comes from running the code on the course machine (Linux · Java 21 · sbt 1.13.1 · Scala 2.13.18), 28 November 2026. Code: `code/solutions-txn` (the project with all solutions). Full log: `verification/solutions_run.log`.

## Guided 1 — Cash withdrawal limit (test first)
- `RulesSpec`: `Guided 1: cash withdrawals up to the limit pass, one penny more is rejected` — passes.
- New: `Violation.CashLimit`, `Rules.cashLimit`, `RuleSettings.maxCashWithdrawal`, `rules.max-cash-withdrawal = 300.00`, read in `AppConfig`.
- `sbt app/run`: still 55 accepted. No transaction is rejected for cash, because every cash withdrawal in November's file is £20–£100. The rule is ready for the day it's needed, and the test proves it works.

## Guided 2 — Configuration overrides (with the packaged JAR)
```
$ TXN_OUTPUT_DIR=/tmp/txn-out java -jar txn-processor.jar      → reports written to /tmp/txn-out/
$ java -Dprocessor.rules.overdraft-fee=10.00 -jar …            → NW-2001 fees 10.00, closing -85.77 (was 15.00, -90.77)
$ java -Dconfig.file=/tmp/bad.conf -jar …   (overdraft-fee misspelt)
ERROR Main$ - invalid configuration: /tmp/bad.conf: 16: No configuration setting found for key 'overdraft-fee'
exit code: 1
```

## Guided 3 — Notifier port
`Notifier` trait; `LogNotifier` in production; `Pipeline` notifies when the result is not `Completed`. Test `Guided 3: a strict limit sends exactly one notification; a normal run sends none` passes; the subject sent is `txn-processor 2026-11: exit code 2`.

## Guided 4 — GitHub
Done on your own account, so there's no course output to show. Check: the pull request shows the `ci` workflow passing before you merge.

## Independent A — Monthly comparison
`core/Compare.scala` (pure) + `CompareSpec` (2 tests, passing): categories appearing in only one month are included; a change from zero has no percentage (`None`); deposits are ignored when reading a previous `accepted.csv`.

## Independent B — Performance guard
`Independent B: 200,000 transactions are processed in under 5 seconds` — passing; measured 3.12 s and 1.75 s on two runs on the course machine (timings vary).

## Independent C — JSON summary
`"com.lihaoyi" %% "ujson" % "4.4.3"` added to `app`. `JsonReport.summary` writes `summary.json`; the pipeline test checks it is written and contains `"accepted": 1`. Real output starts:
```json
{
  "period": "2026-11",
  "accepted": 55,
  "rejected": 5,
  "accounts": [ { "number": "NW-1001", "closing": "261.06" }, …
```
All 25 tests (20 core, 5 app) pass.
