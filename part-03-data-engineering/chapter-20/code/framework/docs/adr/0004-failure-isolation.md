# ADR 0004: Failures are isolated per dataset

**Status:** accepted · **Date:** 2026-11-29

## Context
One unavailable source should not stop unrelated datasets, and nothing should run on top of a failed input.

## Decision
Datasets run in dependency order (`depends_on`). Each runs inside its own error boundary:
- a failure marks that dataset FAILED;
- its dependents are SKIPPED;
- independent datasets continue.

The process exits with code 1 if anything failed, so an orchestrator (Chapter 19) can alert and retry.

## Consequences
- A partial success is normal and visible in `ops.fw_runs`.
- Dependencies must be declared. An undeclared dependency could read stale data, so the catalog and reviews check them.
