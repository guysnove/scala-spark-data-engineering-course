# txn-processor — Major Project 1

A financial transaction processing application (invented bank, synthetic data).

```
core/   pure business logic: model, parsing, rules, processing, summaries (+ unit tests)
app/    the edges: configuration, files, logging, reports, Main (+ tests with fakes)
data/input/  sample input        scripts/ci.sh  the CI checks       docs/  code review checklist
```

- Test: `sbt test`  ·  Run: `sbt app/run`  ·  Package: `sbt app/assembly` → `app/target/scala-2.13/txn-processor.jar`
- Run the JAR: `java -jar app/target/scala-2.13/txn-processor.jar` (settings: `-Dprocessor.output-dir=...` or `TXN_INPUT_FILE=...`)
- Exit codes: 0 completed · 1 failed (missing file, bad config, cannot write) · 2 too many rejections
- Large test file: `sbt "app/runMain txn.app.Generate 200000 data/input/large.csv"`
