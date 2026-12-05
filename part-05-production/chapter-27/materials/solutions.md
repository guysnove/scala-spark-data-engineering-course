# Chapter 27 Solutions

Files: `code/solutions/queries.sql` (A and C), `code/solutions/Detect.scala` and `MbiSpec.scala` (B). All outputs are from real runs on 5 December 2026. Role application ids are shown as role names; `ops/roles.txt` has the mapping.

## A · An access review
The first statement in `queries.sql`, run with `ops/sql.sh`, returned 11 grants. None was flagged `REVIEW`: only the engineer reads restricted tables, which is its purpose.

It did reveal one real gap: **`ops.environment` has no classification**. It is a Chapter 26 table that the policy never listed. Add it to `ClaimsPolicy.tables` (internal; steward: platform) and apply again.

## B · A new detector
Copy `Detect.scala` over `src/main/scala/gov/Detect.scala`, and `MbiSpec.scala` into `src/test/scala/gov/`. Then run `sbt "testOnly gov.MbiSpec gov.DetectSpec"`: 9 tests pass.

The pattern follows CMS's format, C A AN N A AN N A A N N, excluding S, L, O, I, B, Z, with optional dashes. CMS's own example `1EG4-TE5-MK73` matches.

## C · Retention from tags
The second statement in `queries.sql`. Seven tables have a retention in years, and each gets its cutoff date: for example, 7 years gives 2019-12-05, as run on 2026-12-05.

`silver.members` is not in the list, because its retention, "7 years after coverage ends", depends on an event rather than a fixed date. Such rules need a coverage-end date column and a job, not just a tag.
