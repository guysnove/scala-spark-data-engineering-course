# Chapter 4 — Verification record (28 November 2026)

Environment: Linux · OpenJDK 21.0.12 · sbt 1.13.1 · Scala 2.13.18 · VS Code (code-server) 1.117 · Metals 1.72.0.

Performed (real): every program in `oop-basics` (captured runs in `chapter_runs.log`), including `Equality`, `Patterns`, `Objects` and `Stackable`; the two broken programs (`PrivateAccess`: compile error; `MissingCase`: compile warning, then `scala.MatchError` at run time) shown both in Metals and in `sbt compile`; REPL sessions (`r_case`, `r_objects`, `r_option`); the bank-system project (`sbt run`); extension 1 (StudentPaymentCap) and its run; extension 2 (StandingOrder): the real warning `Ledger.scala:48:11: match may not be exhaustive … StandingOrder(_, _, _, _)` and the clean compile after one new case; a debugging session in VS Code with a breakpoint in `Ledger.process` (variables captured: the first transaction's `ctx`; a later hit with `r = MaxSingleWithdrawal(500.00)` and `List.foreach` in the call stack); Guided 1 run in the VS Code terminal; all solutions (`solutions_run.log`), including the real `fee £ 10` formatting bug and its fix, and the real exhaustiveness warning for Guided 2.

Conceptual illustrations: blueprint/object diagram, inheritance and composition diagrams, the memory picture for `eq`/`==`, the stackable-trait diagram, the project design diagram and the case-study diagrams.

Case study reported from NASA's Mars Climate Orbiter Mishap Investigation Board Phase I Report (10 November 1999), as summarised in NASA's safety message of August 2009. Catalyst description from Armbrust et al., SIGMOD 2015.
The bank, its customers, rules and transactions are invented; no real customer data is used.
