# ADR 0008: Extend with classes, not forks

**Status:** accepted · **Date:** 2026-11-29

## Context
No set of built-in transforms covers everything. Teams that can't extend a framework fork it.

## Decision
A transform's `type` is either a built-in name (`dedupe`, `filter`, `derive`, `drop`, `lookup`) or the fully qualified name of a class implementing `fw.Transform`, which is loaded at run time. Validation checks that the class exists. Readers and writers are small objects behind a type switch, ready to become a registry when a fourth team needs a new one.

## Consequences
- The custom PII-masking transform in Guided 4 needed no change to the framework.
- Custom classes must be tested by their owners. The framework can only check that they load.
