# Complete Scala, Apache Spark, and Enterprise Data Engineering

From zero to advanced production systems: 30 chapters, from how computers work to a production-style healthcare claims platform on Azure Databricks. All data is synthetic.

| Part | Chapters | Topic |
|---|---|---|
| I | 1–7 | Scala programming from zero |
| II | 8–13 | Apache Spark foundations, Spark SQL, Delta Lake |
| III | 14–20 | Enterprise data engineering: modelling, ingestion, quality, pipelines, orchestration, frameworks |
| IV | 21–24 | Spark internals, performance, Kafka and Structured Streaming |
| V | 25–29 | Testing, Azure Databricks, governance, CI/CD, operations |
| VI | 30 | Capstone: enterprise healthcare claims platform |

## Versions
Local: JDK 21 · Scala 2.13.18 · sbt 1.13.1 · Apache Spark 4.2.1 · Delta Lake 4.4.1.
Azure Databricks target: Runtime 18 LTS (Spark 4.1.0, Scala 2.13). See [`course-manifest/compatibility-matrix.md`](course-manifest/compatibility-matrix.md).

## Layout
- `part-0N-*/chapter-NN/` — each chapter's code, exercises, solutions and materials
- `projects/` — the four major projects (Ch 7, 20, 24, 30)
- `course-manifest/` — compatibility matrix and production records (what has actually been run)
- `datasets/`, `sql/`, `tests/`, `databricks/`, `infrastructure/`, `github-actions/` — shared assets, added as chapters reach them

No credentials are stored in this repository. Cloud steps state clearly whether they were performed or only documented.
