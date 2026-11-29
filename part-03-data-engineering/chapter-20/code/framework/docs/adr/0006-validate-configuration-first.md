# ADR 0006: Validate the whole configuration before running anything

**Status:** accepted · **Date:** 2026-11-29

## Context
A typo in a JSON specification would otherwise fail half-way through a run, after other datasets had already written.

## Decision
`Validate` checks everything it can without data:
- source types and write modes;
- table names, keys and dependencies (including cycles);
- types and SQL expressions, parsed with Spark's own parser;
- rule severities;
- transform names;
- environment placeholders.

`run` refuses to start if any problem is found, and lists them all.

## Consequences
- Configuration errors are found in seconds, and in CI by a unit test, rather than at night in production.
- Some errors can only appear at run time: a column that doesn't exist in the source, or a missing secret. Lifecycle failure isolation handles those.
