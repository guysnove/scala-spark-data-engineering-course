# Source this. On the course workstation: Azure CLI + Databricks CLI as the course's deploy identity, from ops/local.env
# (git-ignored). In CI (no local.env): the Databricks CLI uses DATABRICKS_CLIENT_ID / DATABRICKS_CLIENT_SECRET from the
# GitHub environment's secrets (OAuth machine-to-machine). Prints nothing either way.
_d="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
export DATABRICKS_HOST="https://adb-7405605496451992.12.azuredatabricks.net"
if [ -f "$_d/local.env" ]; then
  set -a; . "$_d/local.env"; set +a
  export DATABRICKS_AUTH_TYPE=azure-client-secret
  export ARM_CLIENT_ID="$AZURE_CLIENT_ID" ARM_CLIENT_SECRET="$AZURE_CLIENT_SECRET" ARM_TENANT_ID="$AZURE_TENANT_ID"
  export PATH="${TOOLS:-/home/claude}/dbcli:${TOOLS:-/home/claude}/azcli/bin:$PATH" AZURE_CONFIG_DIR="$_d/.azure"
fi
