# fw: a reusable batch data engineering framework (Chapter 20, Major Project 2)

You describe a pipeline as configuration. The framework runs it: it reads incrementally, maps the schema, transforms, validates and quarantines, writes Delta tables idempotently, reconciles, audits and reports.

## Quick start
```
scripts/make-local-secrets.sh && source local.env
sbt "runMain fw.demo.MakeSources"
sbt "runMain fw.Main conf/env/dev.json conf/pipelines/insurance.json validate"
sbt "runMain fw.Main conf/env/dev.json conf/pipelines/insurance.json run"
sbt "runMain fw.demo.NextDay 2026-11-02"          # the next day's changes at the source
sbt "runMain fw.Main conf/env/dev.json conf/pipelines/insurance.json run"
sbt "runMain fw.Main conf/env/dev.json conf/pipelines/insurance.json reprocess payments --from 2026-11-02"
sbt "runMain fw.Main conf/env/dev.json conf/pipelines/insurance.json status"
sbt "runMain fw.Main conf/env/dev.json conf/pipelines/insurance.json catalog"   # writes docs/catalog.md
sbt test
```

## Layout
| Path | What |
|---|---|
| `src/main/scala/fw/Spec.scala`, `Env.scala` | the specification model; environments, placeholders, secrets |
| `Validate.scala` | configuration validation |
| `Readers.scala` | csv, json (file manifest), jdbc (watermark), sql, delta |
| `Transforms.scala` | transformation modules, schema mapping, rules |
| `Writers.scala` | append, overwrite, merge (hash-guarded) |
| `Lifecycle.scala` | dependency order, failure isolation, reconciliation, commit last |
| `Audit.scala` | `ops.fw_runs`, `fw_files`, `fw_watermarks`, quarantine, structured logs |
| `Main.scala` | the command line, reprocessing, the generated catalog |
| `docs/adr/` | architecture decision records: why each design choice was made |
| `conf/` | environments and pipeline specifications |

See `docs/adr/` for the reasoning behind each decision, and the trade-offs.
