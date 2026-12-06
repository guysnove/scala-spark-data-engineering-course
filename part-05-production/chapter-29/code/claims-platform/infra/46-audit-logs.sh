#!/usr/bin/env bash
# Chapter 27, step 4: auditing. Databricks' audit events (who read which table, who ran which query, who read a secret)
# are sent by Azure diagnostic settings to a separate storage account that only the platform team can read.
# (Databricks' system tables offer the same events through SQL, but enabling them needs an account admin.)
set -euo pipefail
HERE="$(cd "$(dirname "$0")/.." && pwd)"; . "$HERE/ops/env.sh"
SA=${AUDIT_ACCOUNT:-staudit1a4668}; RG=$AZURE_RESOURCE_GROUP
echo "== audit storage account $SA (separate from the data lake; LRS; logs are small: cents per month)"
az storage account show -n "$SA" -g "$RG" -o none 2>/dev/null ||
  az storage account create -n "$SA" -g "$RG" -l "$AZURE_LOCATION" --sku Standard_LRS --kind StorageV2 --min-tls-version TLS1_2 \
     --allow-blob-public-access false --https-only true --tags course=scala-spark chapter=27 purpose=audit -o none
echo "== retention: audit logs are deleted after 365 days (lifecycle rule)"
az storage account management-policy create --account-name "$SA" -g "$RG" --policy '{"rules":[{"name":"audit-365-days","enabled":true,"type":"Lifecycle",
  "definition":{"filters":{"blobTypes":["appendBlob","blockBlob"],"prefixMatch":["insights-logs-"]},"actions":{"baseBlob":{"delete":{"daysAfterModificationGreaterThan":365}}}}}]}' -o none
echo "== diagnostic setting on the workspace: which event categories are kept"
WS=$(az resource show -g "$RG" -n dbw-scala-course --resource-type Microsoft.Databricks/workspaces --query id -o tsv)
SAID=$(az storage account show -n "$SA" -g "$RG" --query id -o tsv)
LOGS=$(python3 -c "import json; print(json.dumps([{'category': c, 'enabled': True} for c in ['unityCatalog','databrickssql','secrets','accounts','jobs','clusters','notebook','workspace','sqlPermissions']]))")
az monitor diagnostic-settings create -n audit-to-storage --resource "$WS" --storage-account "$SAID" --logs "$LOGS" -o none
az monitor diagnostic-settings show -n audit-to-storage --resource "$WS" --query "{name:name, destination:storageAccountId, categories:join(', ', logs[?enabled].category)}" -o json |
  sed -E 's#/subscriptions/[^/]+/resourceGroups/#…/resourceGroups/#'
echo "== who may read the audit logs: the platform team (here the deploy identity), read-only"
READER=2a2b9908-6ea1-4ae2-8e65-a410df84e7d1          # built-in role "Storage Blob Data Reader"
SP=${AZURE_CLIENT_OBJECT_ID:-3691030f-1498-4201-b6f4-7625a8d965d4}
NAME=$(python3 -c "import uuid,sys; print(uuid.uuid5(uuid.NAMESPACE_URL, sys.argv[1]))" "$SAID/$SP/$READER")
az rest --method put --url "https://management.azure.com$SAID/providers/Microsoft.Authorization/roleAssignments/$NAME?api-version=2022-04-01" \
  --body "{\"properties\": {\"roleDefinitionId\": \"/subscriptions/$AZURE_SUBSCRIPTION_ID/providers/Microsoft.Authorization/roleDefinitions/$READER\", \"principalId\": \"$SP\", \"principalType\": \"ServicePrincipal\"}}" -o none 2>/dev/null || true
echo "Storage Blob Data Reader -> deploying service principal (no write, no delete: logs can't be altered by the reader)"
