# Source this: Azure CLI + Databricks CLI as the course service principal. Reads ops/local.env (git-ignored); prints nothing.
_d="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"; set -a; . "$_d/local.env"; set +a
export DATABRICKS_HOST="https://adb-7405605496451992.12.azuredatabricks.net" DATABRICKS_AUTH_TYPE=azure-client-secret
export ARM_CLIENT_ID="$AZURE_CLIENT_ID" ARM_CLIENT_SECRET="$AZURE_CLIENT_SECRET" ARM_TENANT_ID="$AZURE_TENANT_ID"
export PATH="${TOOLS:-/home/claude}/dbcli:${TOOLS:-/home/claude}/azcli/bin:$PATH" AZURE_CONFIG_DIR="$_d/.azure"
