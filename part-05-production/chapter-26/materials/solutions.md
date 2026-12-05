# Chapter 26 Solutions

Files: `code/solutions/QualityGate.scala`, `QualityGateSpec.scala`, `queries.sql`, `cost_estimate.py`. Every output below is from a real run (4 December 2026).

## A · A quality gate
Copy `QualityGate.scala` to `src/main/scala/cloud/` and `QualityGateSpec.scala` to `src/test/scala/cloud/`, then `sbt "testOnly cloud.QualityGateSpec"`:
```
QualityGateSpec:
- run 2, day 1 (2,926 of 300,000 quarantined) passes a 2% gate
- run 1, day 1 (98,292 of 300,000: the generator bug) fails it
- exactly at the limit passes; an empty day passes
- impossible counts are refused, not silently accepted
Tests: succeeded 4, failed 0, canceled 0, ignored 0, pending 0
```
To use it, call it in `CloudPipeline` right after the reconciliation `require` and throw on `Left`: the task then fails and the job stops red. (Not deployed in this chapter.)

## B · SQL on the warehouse
Run each statement in `queries.sql` with `bash ops/sql.sh "<statement>"`. B1 returned M06237 (49 claims, 50,895.14 paid) first. B2 returned equal counts in dev and prod for all four tables (bronze 900,000; silver 742,290). The full outputs are shown in the video.

## C · What would it cost to run daily?
`python3 solutions/cost_estimate.py`:
```
prod job, 3 days of input: 6.1 min = $0.053 per run
one day of input per run (cluster start paid each time): ~3.3 min = $0.029 per run
every day for 30 days: $0.86 a month  (+ storage, + any SQL warehouse use)
```
This is an estimate from list prices. The bill in Azure Cost Management is the authority.
