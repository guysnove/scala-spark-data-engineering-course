#!/usr/bin/env bash
# Chapter 26, step 2: Unity Catalog objects over ADLS Gen2.
#  storage credential (the access connector's managed identity) -> external locations (landing, lake)
#  -> one catalog per environment (claims_dev, claims_prod) whose managed tables live in OUR storage account
#  -> schemas bronze, silver, gold, ops; a volume ops.artifacts for the deployed JAR.
# Needs: databricks CLI signed in (ops/db-env.sh). Idempotent: existing objects are kept.
set -euo pipefail
: "${AZURE_SUBSCRIPTION_ID:?}" "${AZURE_RESOURCE_GROUP:?}"
SA=${STORAGE_ACCOUNT:-stscalacourse1a4668}
AC_ID="/subscriptions/$AZURE_SUBSCRIPTION_ID/resourceGroups/$AZURE_RESOURCE_GROUP/providers/Microsoft.Databricks/accessConnectors/ac-scala-course"
ok() { "$@" >/dev/null 2>&1 || true; }

echo "== storage credential"
ok databricks storage-credentials create --json "{\"name\": \"adls_course\", \"azure_managed_identity\": {\"access_connector_id\": \"$AC_ID\"}, \"comment\": \"Access connector ac-scala-course (managed identity)\"}"
databricks storage-credentials get adls_course -o json | jq -r '"\(.name) -> \(.azure_managed_identity.access_connector_id | split("/") | last)"'

echo "== external locations"
for c in landing lake; do
  ok databricks external-locations create "$c" "abfss://$c@$SA.dfs.core.windows.net/" adls_course --comment "ADLS Gen2 container $c"
done
databricks external-locations list -o json | jq -r '.[] | select(.name == "landing" or .name == "lake") | "\(.name)\t\(.url)"' | expand -t 9
echo "== validate: Unity Catalog reads and writes the lake through the managed identity"
databricks storage-credentials validate --json "{\"storage_credential_name\": \"adls_course\", \"external_location_name\": \"lake\"}" -o json \
  | jq -r '.results[] | select(.operation) | "  \(.operation)\t\(.result)"' | expand -t 35
# (the location-level check also tries to set up optional "file events" queues, which need extra Event Grid/queue roles
#  we do not grant: not used in this course)

echo "== catalogs per environment, managed storage in our lake"
for env in dev prod; do
  ok databricks catalogs create "claims_$env" --storage-root "abfss://lake@$SA.dfs.core.windows.net/claims_$env" --comment "Claims pipeline, $env environment"
  for s in bronze silver gold ops; do ok databricks schemas create "$s" "claims_$env"; done
  ok databricks volumes create "claims_$env" ops artifacts MANAGED
done
for env in dev prod; do
  echo "claims_$env: $(databricks schemas list claims_$env -o json | jq -r '[.[].name | select(. != "information_schema")] | sort | join(" ")')" \
       " | storage $(databricks catalogs get claims_$env -o json | jq -r '.storage_root')"
done
databricks volumes list claims_dev ops -o json | jq -r '.[] | "volume \(.full_name) \(.volume_type)"'
