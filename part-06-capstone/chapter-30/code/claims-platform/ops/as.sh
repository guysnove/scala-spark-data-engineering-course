#!/usr/bin/env bash
# as.sh <role> <databricks CLI arguments...> : runs the Databricks CLI as one of the role identities
# (short-lived OAuth secret, as in sql_as.sh). Example: ops/as.sh claims-analyst secrets list-scopes
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"; ROLE=$1; shift; . "$HERE/env.sh"
bash "$HERE/sql_as.sh" "$ROLE" "SELECT 1" >/dev/null     # makes sure a fresh secret exists in ops/.secrets/
APP=$(grep "^$ROLE=" "$HERE/roles.txt" | cut -d= -f2)
DATABRICKS_AUTH_TYPE=oauth-m2m DATABRICKS_CLIENT_ID="$APP" DATABRICKS_CLIENT_SECRET="$(cat "$HERE/.secrets/$ROLE")" databricks "$@"
