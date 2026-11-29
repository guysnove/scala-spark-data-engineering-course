# Chapter 25 Exercises — Testing and Maintaining Production Scala/Spark Pipelines

All exercises use `code/claims-pipeline` and synthetic data only. Run tests with `sbt` from that folder.

## Guided exercises (done with the video)

### Guided 1 · Unit tests for rules
1. Run one suite: `sbt "testOnly pipe.ValidateSpec"`. Read each test name: it should read like the rule.
2. Open `TransformSpec.scala`. Find the test for the "zero is allowed" boundary.
3. Run only the fast tests: `sbt "testOnly * -- -l pipe.Slow"`. Note how long they take.

### Guided 2 · Contracts, properties and edge cases
1. Read `src/test/resources/contracts/claims_v1.json` and `ContractSpec.scala`.
2. Read the fixtures and, for each row, write down what you expect: valid or quarantined (and why), and which version survives.
3. Run `sbt "testOnly pipe.PropertySpec pipe.ContractSpec"`.

### Guided 3 · Integration, regression and CI
1. Run the slow tests: `sbt "testOnly * -- -n pipe.Slow"`.
2. Open `target/test-reports/` and look at one XML report.
3. Run `bin/ci.sh` and read its three stages.

### Guided 4 · Break it on purpose
1. In `Transform.latest`, order by `version` only. Run `sbt "testOnly pipe.LatestSpec pipe.RegressionSpec pipe.PipelineSpec"`. Which tests fail? Which pass, and why?
2. Restore it. In `Transform.gold`, count `APPROVED` claims as paid. Run `GoldSpec` and `RegressionSpec`. Which one catches it?
3. Restore it. Add a fixture file with an extra `currency` column. Run `ContractSpec`. Delete the file.

## Independent exercises

### A · A new rule, test-first
The business adds a rule: a claim amount above 100,000.00 must be quarantined as `amount over limit`.
Write the tests first (over the limit, exactly at the limit, a negative amount, an amount too large for `DECIMAL(12,2)`), see them fail, then add the rule.

### B · Properties of gold
Write a property test for `Transform.gold` on generated silver data (fixed seeds): the sum of `claims` equals the number of silver rows; the sum of `paid` equals the sum of amounts of `PAID` claims; there is one row per member and month.

### C · Your own debt register entry (no code)
Pick one shortcut in the pipeline that is not yet in `docs/tech-debt.md`. Write it as a row: the debt, the risk, a measurable trigger, and the effort.
