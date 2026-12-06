#!/usr/bin/env bash
# Chapter 26, step 1: ADLS Gen2 containers, and secure access to them without keys.
#  - an Access Connector for Azure Databricks: a managed identity (no password, no key) that Unity Catalog uses;
#  - RBAC: "Storage Blob Data Contributor" on the storage account, for that identity and for the deploying principal.
# Needs: az signed in (ops/az-login.sh); AZURE_* variables from local.env. Prints no secrets.
set -euo pipefail
: "${AZURE_SUBSCRIPTION_ID:?}" "${AZURE_RESOURCE_GROUP:?}" "${AZURE_LOCATION:?}"
# the deploying principal's object id (not its client id): role assignments by object id need no directory (Graph) lookup
SP_OBJECT_ID=${AZURE_CLIENT_OBJECT_ID:-3691030f-1498-4201-b6f4-7625a8d965d4}
SA=${STORAGE_ACCOUNT:-stscalacourse1a4668}
SA_ID=$(az storage account show -g "$AZURE_RESOURCE_GROUP" -n "$SA" --query id -o tsv)

echo "== access connector (managed identity for Unity Catalog)"
az resource show -g "$AZURE_RESOURCE_GROUP" -n ac-scala-course --resource-type Microsoft.Databricks/accessConnectors -o none 2>/dev/null ||
az resource create -g "$AZURE_RESOURCE_GROUP" -n ac-scala-course --resource-type Microsoft.Databricks/accessConnectors \
  --api-version 2024-05-01 --is-full-object --properties "{\"location\": \"$AZURE_LOCATION\", \"identity\": {\"type\": \"SystemAssigned\"}, \"properties\": {}, \"tags\": {\"course\": \"scala-spark\", \"chapter\": \"26\"}}" \
  -o none
az resource show -g "$AZURE_RESOURCE_GROUP" -n ac-scala-course --resource-type Microsoft.Databricks/accessConnectors --query "{name:name, identity:identity.type, state:properties.provisioningState}" -o table
AC_PRINCIPAL=$(az resource show -g "$AZURE_RESOURCE_GROUP" -n ac-scala-course --resource-type Microsoft.Databricks/accessConnectors --query identity.principalId -o tsv)

echo "== role assignments on $SA (data plane, least privilege: one storage account)"
# Azure RBAC through the ARM REST API: idempotent (the assignment's name is a hash of scope, principal and role), and no directory lookup.
BLOB_CONTRIBUTOR=ba92f5b4-2d11-453d-a403-e96b0029c9fe     # built-in role "Storage Blob Data Contributor"
assign() {  # $1 principal object id, $2 label
  local name; name=$(printf '%s' "$SA_ID/$1/$BLOB_CONTRIBUTOR" | sha1sum | sed -E 's/^(.{8})(.{4})(.{4})(.{4})(.{12}).*/\1-\2-\3-\4-\5/')
  az rest --method put --url "https://management.azure.com$SA_ID/providers/Microsoft.Authorization/roleAssignments/$name?api-version=2022-04-01" \
    --body "{\"properties\": {\"roleDefinitionId\": \"/subscriptions/$AZURE_SUBSCRIPTION_ID/providers/Microsoft.Authorization/roleDefinitions/$BLOB_CONTRIBUTOR\", \"principalId\": \"$1\", \"principalType\": \"ServicePrincipal\"}}" \
    -o none 2>/dev/null || true
  echo "Storage Blob Data Contributor -> $2"
}
assign "$AC_PRINCIPAL" "access connector (Unity Catalog)"
assign "$SP_OBJECT_ID" "deploying service principal (uploads)"
az rest --method get --url "https://management.azure.com$SA_ID/providers/Microsoft.Authorization/roleAssignments?api-version=2022-04-01&\$filter=atScope()" \
  --query "value[?ends_with(properties.roleDefinitionId, '$BLOB_CONTRIBUTOR')].properties.principalId" -o tsv | sed 's/^/  assigned to principal /'

echo "== containers (wait for RBAC to propagate)"
for c in landing lake; do
  for i in $(seq 1 12); do
    ex=$(az storage fs exists -n $c --account-name "$SA" --auth-mode login --query exists -o tsv 2>/dev/null) || ex=""
    if [ "$ex" = "true" ]; then echo "container $c (exists)"; break; fi
    [ "$ex" = "false" ] && az storage fs create -n $c --account-name "$SA" --auth-mode login -o none 2>/dev/null && { echo "container $c (created)"; break; }
    sleep 15   # no answer yet: the role assignment is still propagating
  done
done
az storage fs list --account-name "$SA" --auth-mode login --query "[].name" -o tsv
