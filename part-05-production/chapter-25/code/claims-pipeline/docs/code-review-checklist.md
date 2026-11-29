# Code review checklist: Scala/Spark pipeline changes

Use it on every pull request. A "no" is a conversation, not an automatic rejection.

## Correctness
- [ ] Does every new or changed rule have a test with a small, hand-checkable example?
- [ ] Are nulls, empty strings and unparseable values handled (and tested)?
- [ ] For de-duplication or "latest" logic: is the ordering total? Could two rows tie? (see BUG-17)
- [ ] Is the change still idempotent: does re-running a day give the same tables?
- [ ] Do the row counts reconcile: read = valid + quarantined?

## Contracts
- [ ] Did the input or output schema change? If yes: contract file updated, consumers told, version bumped.
- [ ] Did gold numbers change? If yes: the golden file was regenerated *on purpose* and the diff explained in the PR.

## Performance (Chapters 21-22)
- [ ] Any new shuffle, `collect()`, UDF or `cache()`? Is it needed?
- [ ] Joins: is the small side small? Any risk of skew on the join key?

## Operations
- [ ] Are new failure modes logged (structured, with the run id)?
- [ ] No credentials, tokens or real personal data in code, tests, fixtures or logs.
- [ ] Is the runbook / README updated if operators need to do something different?

## Tests
- [ ] Fast tests stay fast (no Delta or files outside `Slow` tests).
- [ ] The test fails without the change (was it seen to fail?).
