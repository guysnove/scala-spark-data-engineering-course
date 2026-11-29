# Chapter 25 Workbook — Testing and Maintaining Production Scala/Spark Pipelines

- **Video:** `Chapter_25_Testing_and_Maintaining_Production_Scala_Spark_Pipelines.mp4`
- **Code:** `code/claims-pipeline` (package `pipe`: the pipeline, its tests, `bin/ci.sh`, `docs/`); `code/solutions`.
- **Versions:** Spark 4.2.1 Scala API; Delta Lake 4.4.1; ScalaTest 3.2.19; Scala 2.13.18; Java 21; sbt 1.13.1. No PySpark.
- **Data:** two small synthetic claim files (19 rows) with planted edge cases. No real members or claims.

## Setup and the main commands
```
cd code/claims-pipeline
sbt Test/compile
sbt "testOnly pipe.ValidateSpec"          # one suite
sbt "testOnly * -- -l pipe.Slow"          # fast tests (exclude the Slow tag)
sbt "testOnly * -- -n pipe.Slow"          # slow tests only
sbt test                                  # everything
bin/ci.sh                                 # what CI runs: fast, slow, package; reports in target/reports/{fast,slow}
bin/sample-data.sh && sbt "run data/landing lake 2026-11-01 2026-11-02"   # the pipeline by hand
```

## The suites
| Suite | Kind | Tests | Tag |
|---|---|---|---|
| ParseSpec, ValidateSpec, LatestSpec, GoldSpec | unit | 4 + 6 + 4 + 2 | — |
| ContractSpec | contract / schema | 4 | — |
| PropertySpec | property (12 seeds) | 12 | — |
| StreamingSpec | streaming (MemoryStream) | 1 | — |
| QualitySpec | data quality | 1 | Slow |
| PipelineSpec | integration + incremental | 4 | Slow |
| RegressionSpec | regression (golden file) | 1 | Slow |

## Our results
| Run | Result |
|---|---|
| Fast tests | 33 passed, 33 s (sbt and Spark start included) |
| Slow tests | 6 passed, 74 s |
| bin/ci.sh | 33 + 6 passed, package built; reports for both stages kept |
| Day 1 by hand | read 13 = valid 7 + quarantined 6; silver 5; gold 4 |
| Day 2, and day 2 again | read 6, valid 6; silver 7; gold 6 — identical on the re-run |
| A day with no files | refused: "no input files for 2026-11-09", exit code 1, nothing written |
| Break 1: order by version only | BUG-17 unit test and day-2 integration test failed; regression test passed |
| Break 2: APPROVED counted as paid | gold unit tests passed; regression test failed (M02, 2026-11: 33.10) |
| Break 3: new `currency` column | contract test failed on the header |

## Questions
1. Why did the regression test miss break 1, and the unit tests miss break 2?
2. Which test would you write first for a new rule, and why should you see it fail?
3. What does the day-1 reconciliation (read = valid + quarantined) protect against? Relate it to the case study.
4. Which item in `docs/tech-debt.md` would you pay down first in your organisation, and what is its trigger?
