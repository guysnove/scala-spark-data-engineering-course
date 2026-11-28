# Chapter 5 — Verification record (28 November 2026)

Environment: Linux · OpenJDK 21.0.12 · sbt 1.13.1 · Scala 2.13.18 · VS Code (code-server) 1.117 · Metals 1.72.0.

Performed (real): every program in `collections-fp` (captured runs in `chapter_runs.log`), including the `ArrayIndexOutOfBoundsException`, `NoSuchElementException` and `empty.reduceLeft` cases; the two broken programs (`UpdateList`: `value update is not a member of List[Double]`; `WrongType`: `type mismatch; found BigDecimal, required String`) in Metals and in `sbt compile`; two REPL sessions (`r_lists`, `r_hof`); the `Performance` measurements (numbers vary by machine; the video shows the run captured on 28 November 2026); the transaction-analytics project and its trend extension; all solutions (`solutions_run.log`).

Conceptual illustrations: the collections family diagram, the linked-list diagram, the aliasing diagram, the lambda anatomy, the map/filter/foldLeft/groupBy animations, the pipeline and composition diagrams, the case-study diagrams.

Case study reported from Leveson & Turner, *An Investigation of the Therac-25 Accidents*, IEEE Computer, July 1993. RDD description from Zaharia et al., NSDI 2012.
The transactions, accounts, merchants and customers are synthetic; no real customer data is used.
