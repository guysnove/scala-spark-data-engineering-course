# Code review checklist (txn-processor)

Reviewer: read the description first, then the tests, then the code.

1. **Purpose** — Does the change do what the description says, and nothing else?
2. **Correctness** — Edge cases: empty files, zero and negative amounts, month boundaries, duplicates.
3. **Tests** — Is there a test that fails without the change? Do test names describe behaviour?
4. **Errors** — Data problems are values (Either / Rejection); infrastructure problems are logged and give an exit code.
5. **Purity** — Business logic stays in `core` with no I/O, logging or configuration reads.
6. **Configuration** — No hard-coded paths, limits or secrets; new settings have defaults in `application.conf`.
7. **Logging** — INFO for milestones, WARN for bad data, ERROR for failures; no personal data in logs.
8. **Readability** — Clear names, small functions, comments explain *why*.
9. **Tooling** — `scripts/ci.sh` passes: formatted, lint-clean, tested, packaged.
10. **Tone** — Comment on the code, not the person; suggest, explain, and approve when it's good enough.
