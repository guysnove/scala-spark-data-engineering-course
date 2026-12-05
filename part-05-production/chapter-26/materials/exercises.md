# Chapter 26 Exercises: Azure Databricks, ADLS Gen2, and Enterprise Cloud Data Platforms

All exercises use `code/cloud-claims` and synthetic data only. Commands that run a job or a cluster cost money: each says so. Nothing here needs more than the resources the chapter created.

## Guided exercises (done with the video)

### Guided 1 · Costs and secure access
1. Before creating anything, list each resource in the workbook's table with how it is billed and what it costs while idle. Which one costs money when nothing runs? (The NAT gateway, if `enableNoPublicIp` is true.)
2. Run `bash infra/10-storage-access.sh` twice. The second run must change nothing and finish quickly.
3. Run `az storage account show -n stscalacourse1a4668 -o table`: hierarchical namespace on, public blob access off.
4. Search the code for a storage key or SAS token: `grep -rniE "accountkey|sig=" code/` finds nothing.

### Guided 2 · Unity Catalog and environments
1. Run `bash infra/20-unity-catalog.sh`. Read the validation table: six checks pass through the managed identity.
2. Compare the two catalogs' storage roots. What is the only difference?
3. Open `jobs/render.py`: which parameters change between dev and prod? Is the JAR different?

### Guided 3 · Build and deploy
1. `databricks clusters spark-versions`: which Spark and Scala does `18.x-scala2.13` ship?
2. In `build.sbt`, check that `spark-sql` is `% Provided` and is the cluster's version.
3. `sbt test` (16 tests) and `sbt package`; then `jar tf target/cloud-claims-1.0.4.jar`. How many `org/apache/spark` entries are there?
4. `bash infra/30-deploy.sh dev`; run it again. What does it upload the second time?
5. *(Paid, about $0.05)* `bash ops/runjob.sh dev`, then read the `done` lines in the driver log on the `ops.logs` volume.

### Guided 4 · Query, publish, measure
1. `bash ops/sql.sh "DESCRIBE HISTORY claims_prod.silver.claims"`: find the re-run of day 3.
2. Compare dev and prod silver: row counts and the sum of amounts.
3. Read the `to_sql` log line: do gold and Azure SQL agree on rows and total paid?
4. From the bench logs, which single change made the biggest difference to the write speed?

## Independent exercises

### A · A quality gate
A job that quarantined a third of its input finished green. Write `QualityGate.check(read, quarantined, maxShare)` returning `Right` or `Left(message)`, as a pure function with ScalaTest tests. Check it against the real counts: run 2, day 1 (2,926 of 300,000) must pass a 2% gate; run 1, day 1 (98,292 of 300,000) must fail it. Refuse impossible counts (negative, or more quarantined than read).

### B · SQL on the warehouse
1. The five members with the highest total paid in prod, over all months, from `gold.member_month`.
2. One query proving dev and prod hold the same number of rows in each of the four pipeline tables.

### C · What would it cost to run daily?
From `recorded/runs/*.json` and the list prices in the workbook, compute the cost of each recorded run (cluster minutes × (VM price + DBUs × Jobs price)). Then estimate a month of daily production runs, each processing one day of input and paying the cluster start each time. State clearly that this is an estimate.
