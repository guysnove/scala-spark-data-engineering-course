#!/usr/bin/env bash
# Chapter 27, step 3: secrets. An Azure Key Vault for the course's secrets, and the pseudonymisation key.
# Secret values are generated here, written straight to the vault and the Databricks secret scope, and never printed.
set -euo pipefail
HERE="$(cd "$(dirname "$0")/.." && pwd)"; . "$HERE/ops/env.sh"
KV=${KEY_VAULT:-kv-scala-course-1a4668}; RG=$AZURE_RESOURCE_GROUP; LOC=$AZURE_LOCATION
echo "== key vault $KV (standard tier: billed per operation, about \$0.03 per 10,000)"
# Created through the ARM REST API: 'az keyvault create' looks the caller up in Microsoft Graph, which this network blocks.
# Access policy for the deploy identity by object id; secrets only (no keys, no certificates).
if ! az keyvault show -n "$KV" -g "$RG" -o none 2>/dev/null; then
  az rest --method put --url "https://management.azure.com/subscriptions/$AZURE_SUBSCRIPTION_ID/resourceGroups/$RG/providers/Microsoft.KeyVault/vaults/$KV?api-version=2023-07-01" \
    --body "{\"location\":\"$LOC\",\"tags\":{\"course\":\"scala-spark\",\"chapter\":\"27\"},\"properties\":{\"tenantId\":\"$AZURE_TENANT_ID\",\"sku\":{\"family\":\"A\",\"name\":\"standard\"},
      \"enableRbacAuthorization\":false,\"softDeleteRetentionInDays\":7,\"enableSoftDelete\":true,
      \"accessPolicies\":[{\"tenantId\":\"$AZURE_TENANT_ID\",\"objectId\":\"${AZURE_CLIENT_OBJECT_ID:-3691030f-1498-4201-b6f4-7625a8d965d4}\",\"permissions\":{\"secrets\":[\"get\",\"list\",\"set\",\"delete\"]}}]}}" -o none
  sleep 20
fi
az keyvault show -n "$KV" -g "$RG" --query "{name:name, sku:properties.sku.name, softDelete:properties.enableSoftDelete, softDeleteDays:properties.softDeleteRetentionInDays, purgeProtection:properties.enablePurgeProtection, publicNetwork:properties.publicNetworkAccess}" -o table

echo "== pseudonymisation key: 32 random bytes, generated here and written straight to the vault"
umask 077; T=$(mktemp -p /dev/shm)
if ! az keyvault secret show --vault-name "$KV" -n pseudo-key -o none 2>/dev/null; then
  python3 -c "import secrets,base64; print(base64.b64encode(secrets.token_bytes(32)).decode(), end='')" > "$T"
  az keyvault secret set --vault-name "$KV" -n pseudo-key --file "$T" --tags purpose=pseudonymisation -o none
fi
rm -f "$T"
az keyvault secret list --vault-name "$KV" --query "[].{secret:name, enabled:attributes.enabled, purpose:tags.purpose}" -o table

echo "== a Key Vault-backed secret scope (Databricks reads the vault directly)"
ID=$(az keyvault show -n "$KV" -g "$RG" --query id -o tsv); URI=$(az keyvault show -n "$KV" -g "$RG" --query properties.vaultUri -o tsv)
databricks secrets list-scopes -o json | grep -q '"claims-kv"' || databricks secrets create-scope \
  --json "{\"scope\":\"claims-kv\",\"scope_backend_type\":\"AZURE_KEYVAULT\",\"backend_azure_keyvault\":{\"resource_id\":\"$ID\",\"dns_name\":\"$URI\"}}" 2>&1 | head -3 || true
databricks secrets list-scopes -o json | python3 -c "import sys,json; [print('  scope', s['name'], s.get('backend_type','')) for s in json.load(sys.stdin)]"
echo "== who may read secrets (scope ACLs; workspace admins can always manage scopes)"
for sc in claims claims-kv; do databricks secrets list-acls "$sc" -o json | python3 -c "
import sys,json; ids={l.split('=')[1].strip(): l.split('=')[0] for l in open('$HERE/ops/roles.txt')}
[print(f\"  {'$sc':10} {ids.get(a['principal'], a['principal']):20} {a['permission']}\") for a in json.load(sys.stdin)]"; done
echo "Secrets in 'claims-kv' are read from $KV; Databricks holds get/list on the vault (access policy added when the scope was created):"
az keyvault show -n "$KV" --query "properties.accessPolicies[].{objectId:objectId, secrets:join(',', permissions.secrets)}" -o table
