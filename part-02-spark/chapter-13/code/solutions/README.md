# Chapter 13 solutions

These programs reuse the chapter code and run inside `../spark-lakehouse`, using its data, tables and catalog.

1. In `../spark-lakehouse`, run `MakeShop`.
2. Then run the pipeline: `init`, `run 2026-11-01`, `run 2026-11-02`, `run 2026-11-03`.
3. Then, here, run `sbt "runMain solutions.<Name>"`.

| Name | Exercise |
|---|---|
| TopProductsSql | Guided 4 |
| StatusTransitions | Independent A |
| EraseAndVacuum | Independent B |
| GuardedMerge | Independent C |
