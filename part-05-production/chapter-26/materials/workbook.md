# Chapter 26 Workbook: Azure Databricks, ADLS Gen2, and Enterprise Cloud Data Platforms

- **Video:** `Chapter_26_Azure_Databricks_ADLS_Gen2_and_Enterprise_Cloud_Data_Platforms.mp4`
- **Code:** `code/cloud-claims` (package `cloud`: the Chapter 25 pipeline deployed to Databricks, plus `Probe`, `ToSql`, `SqlBench`, `MakeData`), `infra/` (setup scripts), `ops/` (helper scripts), `jobs/render.py` (job definitions), `notebooks/explore_claims.scala`; `code/solutions`.
- **Recorded runs:** `recorded/`, which holds the Jobs API records of the six paid job runs and the driver logs Databricks delivered to the log volumes.
- **Versions (measured on the cluster):** Databricks Runtime 18 LTS (`18.x-scala2.13`): Spark 4.1.0, Scala 2.13.16, Java 21.0.12 (Azul), Delta bundled with the runtime, Microsoft JDBC driver 12.8. Locally: sbt 1.13.1, Scala 2.13.16, ScalaTest 3.2.19. Scala API only; no PySpark.
- **Data:** synthetic only. `MakeData` generates 300,000 claims per day for three days (about 19 MB of CSV per day). No real members or claims.

## What we created (all in one resource group, `rg-scala-spark-course`, East US 2)
| Resource | Name | Notes |
|---|---|---|
| Storage account (ADLS Gen2, hierarchical namespace, LRS) | `stscalacourse1a4668` | Containers `landing` and `lake`. Public blob access off, TLS 1.2 minimum |
| Access connector (managed identity) | `ac-scala-course` | Holds *Storage Blob Data Contributor* on this one storage account |
| Databricks workspace, Premium | `dbw-scala-course` | `enableNoPublicIp=false` so no NAT gateway (about $33/month idle) |
| Azure SQL Database, free offer, serverless | `sql-scala-course-1a4668-centralus` / `claims` | Central US (East US and East US 2 refused new SQL servers on this subscription); auto-pauses when the free limit is used up |

Deployment identity: a service principal with *Contributor* and *User Access Administrator* on this resource group only. Its secret is in `ops/local.env`, which is git-ignored.

## Unity Catalog
storage credential `adls_course` (the managed identity) → external locations `landing` and `lake` → catalogs `claims_dev` and `claims_prod` (managed storage `abfss://lake@…/claims_<env>`) → schemas `bronze`, `silver`, `gold`, `ops` → volumes `ops.artifacts` (JARs) and `ops.logs` (cluster logs).

## The main commands
```
cd code/cloud-claims
. ops/env.sh                         # tools on PATH, DATABRICKS_HOST, ARM_* from ops/local.env (never printed)
bash infra/10-storage-access.sh      # access connector + role on the storage account + containers (idempotent)
bash infra/20-unity-catalog.sh       # credential, locations, validate, catalogs, schemas, volumes (idempotent)
bash infra/25-azure-sql.sh           # Azure SQL free offer + secret scope 'claims'
sbt test && sbt package              # 16 tests; thin JAR target/cloud-claims-1.0.4.jar (no Spark inside)
bash infra/30-deploy.sh dev          # upload new landing files, JAR to the volume, notebook, create/update the job
bash ops/runjob.sh dev               # run the job and wait (PAID: about $0.05–0.16 per run)
bash ops/sql.sh "SELECT ..."         # SQL on the serverless warehouse (auto-stops after 5 min)
```

## The job (`claims-pipeline-dev`)
`probe` → `day_1` → `day_2` → `day_3` → `day_3_rerun` → { `explore_notebook`, `publish_sql` }, on one single-node job cluster (`Standard_D4ds_v5`, 4 cores, 16 GB; Standard_DS3_v2 was out of capacity), running as the service principal (single-user access mode), with cluster logs going to `/Volumes/claims_dev/ops/logs`. The SQL password reaches the job as `{{secrets/claims/sql-password}}`.

## Key numbers from the real runs (1 December 2026)
| Run | Job | Total | Note |
|---|---|---|---|
| 13:20 | dev | 18.6 min | first cluster start in the workspace: 623 s setup; quarantined 32.8% (generator bug) |
| 13:42 | dev | 9.6 min | generator fixed: under 1% quarantined; JDBC publish 226 s |
| 13:54, 14:05 | bench | 9.9, 13.9 min | JDBC variants: 1,000-row defaults 346 rows/s; bulk copy, 20,000-row batches over 4 connections 17,589–23,121 rows/s |
| 14:21 | prod | 6.1 min | same JAR, `claims_prod` |
| 14:28 | dev | 6.2 min | publish with bulk copy: 68,370 rows in 7.3 s, reconciled |

Silver after three days: 742,290 claims in both dev and prod, amount 928,188,574.28 in each. Delta history of `claims_prod.silver.claims`: the re-run of day 3 is a MERGE with 0 inserted and 0 updated.

## Costs
List prices (East US 2, pay-as-you-go, at the time of recording): D4ds_v5 $0.226/h; Jobs compute $0.30/DBU; all-purpose $0.55/DBU; serverless SQL $0.70/DBU (2X-Small = 4 DBU/h); NAT gateway $0.045/h. The chapter's own estimate: job clusters about $0.56 for 64 minutes of runs, plus at most $2.80 of warehouse time: about $3. **These are estimates**: Azure's Cost Management API returned HTTP 429 (too many requests) throughout, so the billed amount was not read. Check *Cost Management → Cost analysis* in the portal for the real figure.

## Clean-up (when the course is finished)
`az group delete -n rg-scala-spark-course` removes everything above, including the workspace's managed resource group. Unity Catalog's metastore belongs to the Azure account and is not billed by itself.
