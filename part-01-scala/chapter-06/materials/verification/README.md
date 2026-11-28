# Chapter 6 — Verification record (28 November 2026)

Environment: Linux (2 CPU cores) · OpenJDK 21.0.12 · sbt 1.13.1 · Scala 2.13.18 (and Scala 3.3.6 for scala3-demo) · VS Code (code-server) 1.117 · Metals 1.72.0.

Performed (real): every program in `advanced-scala` (captured runs in `chapter_runs.log`); the two broken programs (`Invariant`: type mismatch with the invariance note; `MissingImplicit`: could not find implicit value) in Metals and `sbt compile`; a REPL session (`r_either`); the race-condition experiment (the lost-update count differs on every run; the video shows the captured run); the parallel-speed measurement (captured while the machine was also busy, which the narration states); the Scala 3 project; the async-ingestion project (exit code 2 by design) and the future-date extension, including the compiler's real exhaustiveness warning; Guided 1 run in VS Code; all solutions (`solutions_run.log`).

Conceptual illustrations: variance diagram, type-class diagram, for-comprehension desugaring, Futures timeline, race-condition steps, project design and case-study diagrams.

Case study reported from the ARIANE 5 Flight 501 Inquiry Board report (Paris, 19 July 1996).
All transactions, files, branches and customers are synthetic.
