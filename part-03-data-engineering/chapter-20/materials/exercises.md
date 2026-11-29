# Chapter 20 — Exercises

Work in `code/framework` (run `source local.env` first). Solutions are in `code/solutions` and in `solutions.md`.

To run a solution spec from the framework folder:
```
sbt "runMain fw.Main conf/env/dev.json ../solutions/conf/<spec>.json run"
```
To run a solution program from the solutions folder:
```
sbt "runMain solutions.<Name>"
```

## Guided 1 — Specification and validation (done together)
Read `conf/pipelines/insurance.json`. For each dataset, find:
- its source type;
- its mapping;
- its transforms, rules and target mode.

Validate it. Then validate `broken.json` and match each of its 10 problems to the line that causes it.

## Guided 2 — Components and lifecycle (done together)
Read the components in the order a dataset passes through them:
1. `Readers.scala`
2. `Transforms.scala`: `Mapping`, the modules and `Rules`
3. `Writers.scala`
4. `Lifecycle.runDataset`

Find the line where progress is committed, and explain why it comes last.

## Guided 3 — Operate it (done together)
Run days 1–3, including the wrong-password run. Then:
- recover;
- reprocess payments from 2 November;
- read `status` and the logs;
- run `claim_events` in the test environment;
- list the tables with `fw.demo.ShowTables`.

## Guided 4 — Extend it without changing it
Write a class that implements `fw.Transform` and replaces listed columns with a salted SHA-256 hash.

Use it, by class name, in a new spec that:
- reads `silver.policies`;
- masks `customer`;
- drops the technical columns;
- overwrites `gold.customers_masked`.

The salt must come from a secret, never from the spec.

## Independent A — A new source, configuration only
Add `agents_2026-11-01.csv` as a new dataset, `silver.agents`, merged on `agent_id`. The file is in `code/solutions/data/agents` and has the columns agent_id, name, region and commission.

Requirements:
- Names are trimmed and initcapped.
- Regions are upper case.
- Commission is `decimal(5,2)`.
- A rule rejects commission outside 0–30.

Write no Scala.

## Independent B — Logs are data
Read `logs/*.jsonl` with Spark (Scala), and report:
- how many events and how many runs there are;
- the count per dataset and stage;
- every logged failure, with its run, dataset and error.

## Independent C — What gets rejected?
For each table in the `dev_quarantine` database, report:
- the row count and the number of runs;
- the count per rule, most frequent first;
- two example rows, with the rules they broke.

Explain any row that appears more than once.
