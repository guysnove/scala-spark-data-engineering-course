"""Renders the Databricks job definition (Jobs API 2.2 JSON) for one environment. Same JAR, same tasks; the environment
only changes the catalog (claims_dev / claims_prod) and which tasks run. No secrets here: the SQL password is a
secret reference that Databricks resolves on the cluster."""
import json, sys
env, jar = sys.argv[1], sys.argv[2]
cat = {"bench": "claims_dev", "governance": "claims_prod"}.get(env, f"claims_{env}")
SA = "stscalacourse1a4668"; SQL_SERVER = "sql-scala-course-1a4668-centralus"
SP_APP_ID = "3e53c245-017b-45d5-9b1e-14738b967871"           # the deploying service principal runs the job (no personal account)
landing = f"abfss://landing@{SA}.dfs.core.windows.net/claims"

def task(key, main, params, after=None):
    t = {"task_key": key, "job_cluster_key": "single_node",
         "spark_jar_task": {"main_class_name": main, "parameters": params},
         "libraries": [{"jar": f"/Volumes/{cat}/ops/artifacts/{jar}"}], "timeout_seconds": 1800}
    if after: t["depends_on"] = [{"task_key": after}]
    return t

def day(d, as_of): return ["--catalog=" + cat, "--landing=" + landing, "--day=" + d, "--as_of=" + as_of, "--run_id={{job.run_id}}-{{task.name}}"]

tasks = [task("probe", "cloud.Probe", ["--catalog=" + cat]),
         task("day_1", "cloud.CloudPipeline", day("2026-11-01", "2026-11-01"), "probe"),
         task("day_2", "cloud.CloudPipeline", day("2026-11-02", "2026-11-02"), "day_1"),
         task("day_3", "cloud.CloudPipeline", day("2026-11-03", "2026-11-03"), "day_2"),
         task("day_3_rerun", "cloud.CloudPipeline", day("2026-11-03", "2026-11-03"), "day_3")]
# the notebook runs last, on the same cluster, against this environment's catalog
tasks.append({"task_key": "explore_notebook", "job_cluster_key": "single_node", "depends_on": [{"task_key": "day_3_rerun"}],
              "notebook_task": {"notebook_path": "/Workspace/Shared/claims/explore_claims", "base_parameters": {"catalog": cat}},
              "timeout_seconds": 900})
if env == "bench":                                     # a one-off measurement job (Chapter 26, cloud performance)
    tasks = [task("sql_bench", "cloud.SqlBench", ["--catalog=claims_dev", "--server=" + SQL_SERVER, "--database=claims", "--user=claimsadmin",
                                                     "--variants=bulk_20000_x4,bulk_20000_x1,defaults_x4,bulk_5000_x1,defaults"])]
if env == "dev":
    tasks.append(task("publish_sql", "cloud.ToSql", ["--catalog=" + cat, "--server=" + SQL_SERVER, "--database=claims",
                                                     "--user=claimsadmin", "--table=dbo.member_month"], "day_3_rerun"))

if env == "governance":                                # Chapter 27: synthetic members, the analysts' share, the sensitive-data scan
    tasks = [task("make_members", "gov.MakeMembers", ["--catalog=" + cat]),
             task("deidentify", "gov.Deidentify", ["--catalog=" + cat], "make_members"),
             task("scan", "gov.Scanner", ["--catalog=" + cat, "--run_id={{job.run_id}}"], "deidentify")]

job = {
  "name": "claims-governance-prod" if env == "governance" else f"claims-pipeline-{env}",
  "tags": {"course": "scala-spark", "chapter": "27" if env == "governance" else "26", "environment": "prod" if env == "governance" else env},
  "max_concurrent_runs": 1,
  "run_as": {"service_principal_name": SP_APP_ID},
  "job_clusters": [{"job_cluster_key": "single_node", "new_cluster": {
      "spark_version": "18.x-scala2.13",              # Databricks Runtime 18 LTS: Spark 4.1.0, Scala 2.13, JDK 21
      "node_type_id": "Standard_D4ds_v5",              # 4 vCPU / 16 GB: the free subscription allows 4 cores in total
      "num_workers": 0,                                # single node: the driver runs the tasks itself
      "spark_conf": {"spark.master": "local[*, 4]", "spark.databricks.cluster.profile": "singleNode",
                     "spark.sql.shuffle.partitions": "8",
                     "spark.claims.sql.password": "{{secrets/claims/sql-password}}",
                     "spark.claims.pseudo.key": "{{secrets/claims-kv/pseudo-key}}"},   # read from Azure Key Vault
      "custom_tags": {"ResourceClass": "SingleNode", "course": "scala-spark", "environment": env},
      "data_security_mode": "SINGLE_USER", "single_user_name": SP_APP_ID,
      "azure_attributes": {"availability": "ON_DEMAND_AZURE"},
      "cluster_log_conf": {"volumes": {"destination": f"/Volumes/{cat}/ops/logs"}}}}],
  "tasks": tasks,
}
print(json.dumps(job, indent=1))
