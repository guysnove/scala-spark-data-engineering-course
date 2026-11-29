# ADR 0001: Pipelines are configuration; the framework is code

**Status:** accepted · **Date:** 2026-11-29

## Context
Teams keep writing the same Spark job: read a source, rename and cast columns, validate, write a Delta table, record what happened. Each copy differs slightly, so each needs its own fixes.

## Decision
A pipeline is a JSON specification (`conf/pipelines/*.json`): datasets, sources, mapping, rules, transforms, targets and dependencies. The framework (`fw`) is the only code that runs it. Every dataset goes through the same lifecycle:
1. read;
2. map;
3. transform;
4. validate;
5. write;
6. reconcile;
7. commit;
8. audit.

## Consequences
- A new source or table is usually a reviewed configuration change, with no new code.
- Behaviour is consistent: every dataset is audited, quarantined and reconciled in the same way.
- Errors in a specification surface at run time, not compile time, so specifications are validated before anything runs (ADR 0006) and tested in CI.
- Unusual logic doesn't fit a template. Custom transforms are classes (ADR 0008), and a dataset can always be a `sql` source.
