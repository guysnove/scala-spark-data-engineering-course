# Chapter 22 — Exercises

Run from `code/catalyst` after `opt.MakeData` (and `opt.Stats` before Independent B). Solutions: `code/solutions`, run with `sbt "runMain solutions.<Name> [args]"`.

## Guided 1 — Plans and rules (done together)
Run `opt.Plans` and `opt.Rules`. Name every change between the analyzed and optimized plans, and explain the benchmark results.

## Guided 2 — Statistics, joins and AQE (done together)
Run `opt.Stats`, `opt.Joins` and `opt.Aqe`. Compare estimates with true counts; identify each join strategy in the plans.

## Guided 3 — Memory and reliability (done together)
Run `opt.Memory java`, `opt.Memory kryo`, `opt.Lineage`, and `bin/run-with-heap.sh 1g opt.Oom collect|guard|iterator|write`.

## Guided 4 — The project (done together)
Run `opt.Diagnose` and `opt.Pipeline`. Name the six problems; read the benchmark; check the verification.

## Independent A — Which fix mattered?
Starting from the inefficient pipeline, remove its problems one at a time, cumulatively: RDD round trip, UDFs, AQE/broadcast off, cache, global sort. Benchmark each step (warm-up + 3 runs, median) and prove all outputs are identical.

## Independent B — Statistics change the plan
Copy `lake.claims` to a new table (no statistics). With AQE off, join claims to the members having a claim with `amount > 2019.50`. Show the plan, estimate and time before and after `ANALYZE TABLE … FOR COLUMNS member_id, amount` with CBO on.

## Independent C — Java vs Kryo in a shuffle
`groupByKey` an RDD of `ClaimRow` objects by member with each serializer (the serializer is fixed at start: run twice). Report shuffle bytes, time (warm run) and GC.
