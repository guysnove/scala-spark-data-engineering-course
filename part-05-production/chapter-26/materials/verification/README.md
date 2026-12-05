# Chapter 26: verification record (1–4 December 2026)

## Environment
- Azure free account (subscription created 1 December 2026, $200 credit; course cap agreed with the learner: $100). Region East US 2; the Azure SQL server is in Central US.
- Databricks workspace `dbw-scala-course` (Premium) with Unity Catalog; job clusters on Databricks Runtime 18 LTS: Spark 4.1.0, Scala 2.13.16, Java 21.0.12 (Azul), measured by `cloud.Probe` on the cluster.
- Local: Linux, OpenJDK 21, sbt 1.13.1, Scala 2.13.16, ScalaTest 3.2.19; Azure CLI and Databricks CLI 1.28.0; VS Code (code-server) 1.117 with Metals 1.6.9 for code screenshots.

## Performed (real; shown in the video)
- **1 December, live:** resource group, storage account (ADLS Gen2), access connector, role assignments, Databricks workspace (created twice, see findings), Unity Catalog credential, locations, catalogs, schemas and volumes, Azure SQL free database and secret scope; JAR builds 1.0.0–1.0.3; six paid job runs (dev ×3, bench ×2, prod ×1), the notebook task, and the JDBC publish.
- **4 December, re-run live for the recording:** listings of the resource group, storage account, workspace, landing files, SQL database and firewall; `infra/10-storage-access.sh` and `infra/20-unity-catalog.sh` (idempotent re-runs, including the six-check validation through the managed identity); `databricks clusters spark-versions`; `sbt test` (16 passed) and `sbt package` (1.0.4, 52,263 bytes, 0 Spark classes); `infra/30-deploy.sh dev` (uploaded the 1.0.4 JAR, updated the job); every SQL query shown, on the serverless warehouse; solutions A, B and C.
- **Recorded, not re-run:** the paid job runs are shown from their real records, pulled back from Databricks after a reset of the course workstation: the Jobs API run records (`recorded/runs/`) and the driver logs that Databricks delivered to the `ops.logs` volume (`recorded/logs/`). Screens built from them are labelled "recorded run".

## Not performed (documented only)
- **Azure Synapse Analytics:** explained and compared, not provisioned (cost and the credit window).
- **Azure Key Vault–backed secret scope:** the Databricks-backed scope was used. Key Vault is covered in Chapter 27.
- **Private networking (VNet injection, private endpoints):** documented only.
- **Actual cost:** the Azure Cost Management API returned HTTP 429 on every attempt, so the billed amount was not read. Costs in the video and solutions are **estimates** from list prices and the recorded run times, and are labelled so.

## Findings recorded honestly
- **NAT gateway.** The first workspace was created with secure cluster connectivity (`enableNoPublicIp=true`), which adds a NAT gateway billed every hour (about $33/month). That cannot be changed after creation, so the workspace was deleted and recreated with `enableNoPublicIp=false`.
- **Capacity.** Standard_DS3_v2 was out of capacity in East US 2; jobs use Standard_D4ds_v5. East US and East US 2 refused new Azure SQL servers on this subscription, so the server is in Central US.
- **First run setup: 623 s.** The first cluster in a new workspace took more than ten minutes to start; later runs took about 112 s.
- **Generator bug.** Run 1 finished green but quarantined 32.8% of day 1: our synthetic generator gave service dates after the file day. The pipeline was right; the generator was fixed (exercise A adds a gate so this fails a job).
- **Probe.** An early version of `Probe` reported a Delta version that did not match the runtime; it now reports Delta as bundled with the runtime.
- **Slow JDBC publish.** 226–261 s for about 68,000 rows. A benchmark of variants showed bulk copy with 20,000-row batches over 4 connections at 17,589–23,121 rows/s against 346 rows/s for the defaults (about 50×). The final dev run published 68,370 rows in 7.3 s and reconciled rows and total paid.
- **Missing add-opens.** Moving to Spark 4.1.0 locally broke 3 tests until `sun.util.calendar` was opened in the test JVM.
- **Push protection.** A commit accidentally included the Azure CLI cache (`ops/.azure`), which contains the service principal's secret. GitHub's secret scanning refused the push; the commit was rewritten and the folder git-ignored. The secret never reached GitHub.
- **Idempotency bug found during recording.** Re-running `infra/10-storage-access.sh` waited about three minutes per container, because "container already exists" was treated like a permissions delay. The script now checks for the container first.
- **Video tool rebuilt.** The course workstation was reset after Chapter 25; the slide and narration engine was rebuilt to match the earlier chapters' style (same voice, layout and colours). While matching, we found that in Chapter 25 (and possibly earlier chapters) the title scene is blank for its first ~45 seconds; the rebuilt engine draws it.
- **Output filtering.** ANSI colours, CLI upgrade hints, Java proxy-setting lines and a Python warning from the Azure CLI are removed; long storage paths are shortened with "…"; secrets are masked as `********`.

## Nothing left running
After recording: all clusters TERMINATED, the SQL warehouse STOPPED (auto-stop 5 min), and the Azure SQL database auto-pauses.

## Data and sources
All data synthetic. Case study: OCC news release 2020-101; the technical mechanism as reported by the press.
