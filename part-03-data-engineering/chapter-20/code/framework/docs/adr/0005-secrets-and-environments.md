# ADR 0005: Secrets come from the environment; environments differ by configuration only

**Status:** accepted · **Date:** 2026-11-29

## Context
The same pipeline runs in dev, test and production. Credentials must never be in git or in logs.

## Decision
- **Placeholders:** specifications use `${env:name}` for environment settings, `${db:name}` for database names, and `${secret:NAME}` for secrets.
- **Environment files:** each one (`conf/env/*.json`) holds the settings and a database prefix (`dev_`, `test_`).
- **Secrets:** they are read from process environment variables. A secret store (Key Vault, Secrets Manager, Vault) injects them at run time. Locally, `scripts/make-local-secrets.sh` writes a git-ignored `local.env`.
- **Logs:** secrets never appear in logs; `Env.mask` shows two characters at each end.

## Consequences
- Promoting a pipeline means changing the environment file, never the specification.
- A missing secret fails the dataset with a clear message, without printing the secret's value.
