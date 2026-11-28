# Chapter 6 — Advanced Scala Programming and Type-Safe Applications

| Folder | What it is |
|---|---|
| `advanced-scala/` | AdvancedPatterns, Generics, Variance, OptionTryEither, ErrorModel, Exceptions, ForComprehensions, Currying, Implicits, JavaInterop, Futures, ThreadSafety, ParallelSpeed; `broken/` Invariant, MissingImplicit |
| `scala3-demo/` | the same ideas in Scala 3.3.6: enum, given/using, extension, @main |
| `async-ingestion/` | the project: parallel file ingestion with Either-based validation, an error ADT, duplicate detection, error reports and a partial-success exit code; `extensions/README.txt` the future-date rule |
| `solutions/`, `solutions-ingestion/` | exercise solutions |
| `materials/` | workbook, exercises, solutions, quiz, references, verification record |

Run the project: `cd async-ingestion && sbt run` (exits with code 2 because `branch-leeds.csv` is deliberately missing).
