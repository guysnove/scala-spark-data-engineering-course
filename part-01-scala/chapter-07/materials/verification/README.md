# Chapter 7 — Verification record (28 November 2026)

Environment: Linux (2 CPU cores) · OpenJDK 21.0.12 · sbt 1.13.1 · Scala 2.13.18 · VS Code (code-server) 1.117 · Metals 1.72.0 · ScalaTest 3.2.19 · Typesafe Config 1.4.3 · scala-logging 3.9.5 · Logback 1.5.18 · sbt-scalafmt 2.5.4 (Scalafmt 3.9.4) · sbt-scalafix 0.14.3 · sbt-assembly 2.3.1.

Performed (real, captured in `chapter_runs.log`):
- `sbt projects`, the dependency listing and tree, `sbt test` (20 tests).
- A deliberate `>=` → `>` bug caught by `RulesSpec`, then fixed.
- `sbt app/run` and its reports and log file.
- A Scalafmt check failure and fix; a Scalafix check and fix of an unused import.
- A VS Code debugging session in `Processor`.
- `app/assembly` and the JAR run with three configurations (exit codes 0, 2, 1).
- A 200,000-line Java Flight Recorder profile (`jfr view hot-methods`, `jfr view gc`, `jfr summary`).
- A local Git repository: init, commit, branch, diff, merge, and the VS Code diff view.
- `scripts/ci.sh` locally.
- Guided 1, run in VS Code.
- All solutions (`solutions_run.log`).

Documented, not performed: pushing to GitHub, pull requests, reviews on GitHub, and running `.github/workflows/ci.yml` on GitHub Actions. The same checks were run locally with `scripts/ci.sh`.

Profiling note: a single-pass replacement for `largestPayments` was tried while preparing the chapter. It made no measurable difference, so the simpler code was kept, as the narration says.

During production, Maven Central briefly answered HTTP 429 (rate limiting). The capture script waits and retries.

Conceptual illustrations: project structure, semantic versioning, testing pyramid, life of a transaction, GitHub flow, case-study diagrams. Case study from Cloudflare's own report of 2 July 2019.
All data is synthetic.
