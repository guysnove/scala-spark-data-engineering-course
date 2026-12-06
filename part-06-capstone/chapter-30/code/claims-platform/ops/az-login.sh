#!/usr/bin/env bash
# Signs the Azure CLI in as the course's service principal. Reads local.env (never committed); prints no secrets.
set -euo pipefail
. "$(dirname "$0")/env.sh"
az config set core.collect_telemetry=false extension.use_dynamic_install=no -o none 2>/dev/null || true
az login --service-principal -u "$AZURE_CLIENT_ID" -p "$AZURE_CLIENT_SECRET" --tenant "$AZURE_TENANT_ID" -o none
az account set -s "$AZURE_SUBSCRIPTION_ID"
az account show --query "{subscription:name, user:user.type}" -o table
