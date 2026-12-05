#!/usr/bin/env bash
# Chapter 26, step 4: deploy. Landing files to ADLS Gen2; the JAR to the environment's Unity Catalog volume;
# the job definition to Databricks (created, or reset to this definition if it exists).
# Usage: infra/30-deploy.sh dev|prod|bench      Needs: az + databricks CLI signed in; sbt package done.
set -euo pipefail
ENV=${1:?dev, prod, bench or governance}; CAT=claims_${ENV/bench/dev}; CAT=${CAT/governance/prod}; HERE="$(cd "$(dirname "$0")/.." && pwd)"
SA=${STORAGE_ACCOUNT:-stscalacourse1a4668}
JAR=$(ls "$HERE"/target/claims-governance-*.jar | sort -V | tail -1); JAR_NAME=$(basename "$JAR")

echo "== landing files -> abfss://landing@$SA/claims/ (only new ones are uploaded)"
for f in "$HERE"/data/landing/claims_*.csv; do
  [ -f "$f" ] || continue
  az storage fs file exists -f landing --path "claims/$(basename "$f")" --account-name "$SA" --auth-mode login -o tsv | grep -q True ||
    az storage fs file upload -f landing --path "claims/$(basename "$f")" -s "$f" --account-name "$SA" --auth-mode login -o none
done
az storage fs file list -f landing --path claims --account-name "$SA" --auth-mode login --query "[].{file:name, bytes:contentLength}" -o table

echo "== $JAR_NAME -> /Volumes/$CAT/ops/artifacts/"
databricks volumes create "$CAT" ops logs MANAGED >/dev/null 2>&1 || true
databricks fs cp --overwrite "$JAR" "dbfs:/Volumes/$CAT/ops/artifacts/$JAR_NAME"
databricks fs ls "dbfs:/Volumes/$CAT/ops/artifacts/" -l

echo "== notebook -> /Workspace/Shared/claims/explore_claims"
databricks workspace mkdirs /Workspace/Shared/claims
databricks workspace import /Workspace/Shared/claims/explore_claims --file "$HERE/notebooks/explore_claims.scala" --language SCALA --format SOURCE --overwrite
databricks workspace list /Workspace/Shared/claims -o json | python3 -c "import sys,json; [print(' ', o['path'], o['object_type'], o.get('language','')) for o in json.load(sys.stdin)]"

JOB=claims-pipeline-$ENV; [ "$ENV" = governance ] && JOB=claims-governance-prod
echo "== job $JOB"
python3 "$HERE/jobs/render.py" "$ENV" "$JAR_NAME" > "/tmp/job-$ENV.json"
ID=$(databricks jobs list --name "$JOB" -o json | python3 -c "import sys,json; d=json.load(sys.stdin); print(d[0]['job_id'] if d else '')")
if [ -z "$ID" ]; then ID=$(databricks jobs create --json @"/tmp/job-$ENV.json" -o json | python3 -c "import sys,json; print(json.load(sys.stdin)['job_id'])"); echo "created job $ID"
else databricks jobs reset --json "{\"job_id\": $ID, \"new_settings\": $(cat /tmp/job-$ENV.json)}"; echo "updated job $ID"; fi
databricks jobs get "$ID" -o json | python3 -c "
import sys,json; s=json.load(sys.stdin)['settings']
for t in s['tasks']: print(f\"  task {t['task_key']:16} after {','.join(d['task_key'] for d in t.get('depends_on',[])) or '-':14} {t.get('spark_jar_task',{}).get('main_class_name') or t['notebook_task']['notebook_path']}\")"
