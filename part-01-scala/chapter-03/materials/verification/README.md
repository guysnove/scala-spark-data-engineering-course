# Chapter 3 — Verification record (28 November 2026)

Environment: Linux · OpenJDK 21.0.12 · sbt 1.13.1 · Scala 2.13.18 · VS Code (code-server) 1.117 · Metals 1.72.0.

Performed (real): every program in `control-flow` (outputs shown are captured runs), including the MatchError and the StackOverflowError; the two compile errors (Metals diagnostics and `sbt compile`); `AskAgain` with typed input; the banking calculator with `rules.conf` and `rules-relaxed.conf`; a debugging session in VS Code with a breakpoint in `validate` (variables captured: first transaction DEPOSIT 1850.00; fourth WITHDRAWAL 350.00 with withdrawnToday 300.00); all solutions (`solutions_run.log`).

Conceptual illustrations: computational-thinking cards, pseudocode, flowchart, while-loop and call-stack animations.

Case study reported from the SEC order on Knight Capital Americas LLC (Release No. 70694, 2013).
The bank, its rules and its transactions are invented.
