# Chapter 7 Workbook — Professional Scala Engineering (Major Project 1)

Video: `Chapter_07_Professional_Scala_Engineering.mp4`. Code: `code/txn-processor` (the project), `code/solutions-txn` (the project with all exercise solutions).

## Learning objectives
Project organisation · sbt settings, tasks, scopes, plugins · dependencies, `%` vs `%%`, dependency trees and evictions · multi-module builds · reusable libraries · environment configuration (Typesafe Config) · logging (scala-logging + Logback) · error-handling architecture · ScalaTest unit tests · test doubles · Scalafmt and Scalafix · debugging in VS Code · profiling with Java Flight Recorder · packaging a fat JAR (sbt-assembly) · Git and GitHub · code reviews · CI · clean code.

## The project at a glance
```
txn-processor/
  build.sbt                    core + app modules, common settings, assembly
  project/plugins.sbt          sbt-scalafmt, sbt-scalafix, sbt-assembly, dependency tree
  core/  Model, Errors, Parser, Rules, Processor, Summary   (+ ParserSpec, RulesSpec, ProcessorSpec, SummarySpec)
  app/   AppConfig, Ports, Reports, Pipeline, Main, Generate (+ PipelineSpec with fakes)
         resources/application.conf, logback.xml
  data/input/                  synthetic accounts and November 2026 transactions
  scripts/ci.sh  .github/workflows/ci.yml  docs/CODE_REVIEW.md  .scalafmt.conf  .scalafix.conf
```

## Command card
| Command | What it does |
|---|---|
| `sbt projects` | list modules |
| `sbt "show app/libraryDependencies"` · `sbt app/dependencyTree` | direct dependencies · the full tree with evictions |
| `sbt test` · `sbt "core/testOnly txn.core.RulesSpec"` | all tests · one suite |
| `sbt app/run` | run (from the project root) |
| `sbt scalafmtAll` · `sbt scalafmtCheckAll` | format · check formatting |
| `sbt scalafixAll` · `sbt "scalafixAll --check"` | apply rules · check rules |
| `sbt app/assembly` | build `app/target/scala-2.13/txn-processor.jar` |
| `java -Dprocessor.output-dir=/tmp/out -jar …jar` · `TXN_INPUT_FILE=… java -jar …jar` | override settings |
| `java -XX:StartFlightRecording=filename=profile.jfr,settings=profile -jar …` · `jfr view hot-methods profile.jfr` | profile |
| `./scripts/ci.sh` | the CI checks: format, lint, test, package |

## Exit codes
0 completed · 1 failed (missing/unreadable file, bad configuration, cannot write reports) · 2 too many rejections (reports still written).

## Real results from the course machine
| Run | Result |
|---|---|
| `sbt test` | 20 tests (16 core, 4 app), all passed |
| `>=` changed to `>` in the overdraft rule | `a student may go overdrawn down to exactly the limit *** FAILED ***` — `Left(Overdraft(-100.00, 100))` |
| `sbt app/run` | 64 lines; 4 format errors; 55 accepted; 5 rejected; 1 overdraft fee; exit code 0 |
| summary | NW-1001 closes at 261.06; NW-2001 (student) at −90.77 after a £15 fee |
| `scalafmtCheckAll` on a mis-formatted file | `Summary.scala isn't formatted properly!`; `scalafmtAll` restores it byte for byte |
| unused import | compiler warning; `scalafixAll --check` shows the diff; `scalafixAll` removes it |
| `app/assembly` | `txn-processor.jar`, about 11 MB |
| JAR with `-Dprocessor.max-rejection-rate=0.05` | exit code 2 · with a missing input file: exit code 1 |
| 200,000-line profile | a few seconds; see the video for the hot methods and GC view |
| `./scripts/ci.sh` | "CI checks passed: formatted, lint-clean, tested, packaged." |

## Troubleshooting
| You see | Cause | Fix |
|---|---|---|
| `Server returned HTTP response code: 429` | repository rate limit | wait and retry; company mirror |
| `No configuration setting found for key …` | misspelt / missing key | compare with application.conf |
| `deduplicate: different file contents found` | same file in two JARs | `assemblyMergeStrategy` |
| `SLF4J: No SLF4J providers were found` | no logging implementation | add `logback-classic` |
| `isn't formatted properly!` | formatting | `sbt scalafmtAll` |
| `unresolved dependency … lib` without `_2.13` | `%` used for a Scala library | `%%` |
