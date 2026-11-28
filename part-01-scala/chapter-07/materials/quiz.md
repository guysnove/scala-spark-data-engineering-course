# Chapter 7 — Knowledge check (answers at the bottom)
1. sbt setting vs task: A) none B) setting computed once at load; task runs each time C) tasks only for tests D) settings can't be scoped
2. Why doesn't core depend on Config or Logback? A) too slow B) pure, testable, reusable logic C) sbt forbids it D) Scala can't use Java libraries
3. `input-file = ${?TXN_INPUT_FILE}`: A) variable required B) override if the variable exists C) delete the setting D) read a file of that name
4. A badly formatted CSV line is: A) an exception that stops the run B) a value: counted, WARN, reported C) silently skipped D) fixed by guessing
5. Most likely to catch `>` vs `>=`: A) far below the limit B) exactly at and just past the limit C) no data D) a performance test
6. `RecordingSink` is: A) a Mockito mock B) a hand-written double that records writes C) a file writer D) a logger
7. `sbt app/assembly` produces: A) a Docker image B) one JAR with our code and all libraries C) only our classes D) a ZIP of sources
8. Before optimising: A) rewrite in Java B) measure with a profiler on realistic input C) add threads D) remove tests

Answers: 1 B · 2 B · 3 B · 4 B · 5 B · 6 B · 7 B · 8 B
