#!/usr/bin/env bash
# seed_enrollment.sh initial|changed : sets the synthetic enrollment system's table (Azure SQL dbo.member_plans) to one of
# its two states, with a one-time job run (runs submit) as the deploy identity. Not part of the platform: it plays the
# part of the other system. Prints the run's result and the job's log line.
set -euo pipefail
HERE="$(cd "$(dirname "$0")/.." && pwd)"; . "$HERE/ops/env.sh"; cd /tmp
STATE=${1:?initial or changed}; V=$(sed -nE 's/^ThisBuild \/ version +:= "([0-9.]+)".*/\1/p' "$HERE/build.sbt"); JAR=/Volumes/claims_dev/ops/artifacts/tools/claims-platform-$V.jar
databricks fs cp --overwrite "$HERE/target/claims-platform-$V.jar" "dbfs:$JAR" >/dev/null
BODY=$(cat <<J
{"run_name": "seed-enrollment-$STATE", "timeout_seconds": 1800,
 "tasks": [{"task_key": "seed", "new_cluster": {"spark_version": "18.x-scala2.13", "node_type_id": "Standard_D4ds_v5", "num_workers": 0,
   "spark_conf": {"spark.master": "local[*, 4]", "spark.databricks.cluster.profile": "singleNode", "spark.claims.sql.password": "{{secrets/claims/sql-password}}"},
   "custom_tags": {"ResourceClass": "SingleNode", "cost_center": "claims-platform", "course": "scala-spark"}, "data_security_mode": "SINGLE_USER",
   "single_user_name": "3e53c245-017b-45d5-9b1e-14738b967871", "azure_attributes": {"availability": "ON_DEMAND_AZURE"},
   "cluster_log_conf": {"volumes": {"destination": "/Volumes/claims_dev/ops/logs"}}},
  "spark_jar_task": {"main_class_name": "platform.SeedEnrollment", "parameters": ["--state=$STATE", "--server=sql-scala-course-1a4668-centralus", "--database=claims", "--user=claimsadmin"]},
  "libraries": [{"jar": "$JAR"}]}]}
J
)
RUN=$(databricks jobs submit --json "$BODY" --no-wait -o json | python3 -c "import sys,json; print(json.load(sys.stdin)['run_id'])"); echo "seed-enrollment-$STATE: run $RUN"
while true; do s=$(databricks jobs get-run "$RUN" -o json); st=$(echo "$s" | python3 -c "import sys,json; r=json.load(sys.stdin)['state']; print(r['life_cycle_state'], r.get('result_state',''))")
  case "$st" in TERMINATED*|INTERNAL_ERROR*|SKIPPED*) break;; esac; sleep 20; done
echo "$s" | python3 -c "import sys,json; r=json.load(sys.stdin); t=r['tasks'][0]; print(r['state'].get('result_state'), f\"setup {t['setup_duration']//1000} s, run {t['execution_duration']//1000} s\")"
C=$(echo "$s" | python3 -c "import sys,json; print(json.load(sys.stdin)['tasks'][0]['cluster_instance']['cluster_id'])")
sleep 30; databricks fs cat "dbfs:/Volumes/claims_dev/ops/logs/$C/driver/stdout" 2>/dev/null | grep '"seed_enrollment"' || databricks jobs get-run-output "$(echo "$s" | python3 -c "import sys,json; print(json.load(sys.stdin)['tasks'][0]['run_id'])")" -o json | python3 -c "import sys,json; print(json.load(sys.stdin).get('error',''))"
