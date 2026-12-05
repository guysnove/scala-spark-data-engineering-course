# Chapter 26 Quiz (answers at the end)

1. Why does the cloud build mark Spark as `provided`? (a) faster compile (b) the cluster supplies Spark; packaging ours would put two Sparks on the class path (c) Databricks forbids Spark JARs (d) only tests need it
2. The cluster runs Spark 4.1.0; the course used 4.2.1 locally. What do we compile against? (a) 4.2.1 (b) 4.1.0 (c) either (d) Maven's latest
3. How does Databricks reach ADLS Gen2 with no keys? (a) account key in the job (b) SAS token (c) a managed identity via a Unity Catalog storage credential (d) public blob access
4. What separates dev from prod? (a) code branches (b) the catalog and its storage folder, passed as parameters; same JAR (c) Spark versions (d) nothing
5. Run 1 finished green but quarantined a third of the rows. Why? (a) Spark bug (b) the generator produced service dates after the file day (c) permissions (d) the warehouse
6. Which change made the JDBC publish about 50× faster? (a) a bigger cluster (b) bulk copy, 20,000-row batches, 4 connections (c) no encryption (d) moving the database
7. Why was the first workspace deleted and recreated? (a) wrong region (b) an always-on NAT gateway (~$33/month) that can't be removed later (c) no Unity Catalog (d) trial expired
8. Silver's version 5 is a MERGE with 0 inserted, 0 updated. What does it show? (a) a failed job (b) the day-3 re-run changed nothing: the load is idempotent (c) data loss (d) OPTIMIZE removed rows

**Answers:** 1 b · 2 b · 3 c · 4 b · 5 b · 6 b · 7 b · 8 b
