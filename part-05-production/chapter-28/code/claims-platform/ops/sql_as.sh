#!/usr/bin/env bash
# sql_as.sh <role> "<statement>" : runs SQL as one of the role identities, to see what that role can and can't do.
# The role's credential is a short-lived OAuth secret (1 hour), created by the deploy identity and kept only in
# ops/.secrets/ (git-ignored); it is never printed.
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"; ROLE=$1; . "$HERE/env.sh"
APP=$(grep "^$ROLE=" "$HERE/roles.txt" | cut -d= -f2)
mkdir -p "$HERE/.secrets"; chmod 700 "$HERE/.secrets"; F="$HERE/.secrets/$ROLE"
if [ ! -f "$F" ] || [ $(( $(date +%s) - $(stat -c %Y "$F") )) -gt 3000 ]; then
  ID=$(databricks service-principals list --filter "applicationId eq '$APP'" -o json | python3 -c "import sys,json; print(json.load(sys.stdin)[0]['id'])")
  databricks api post "/api/2.0/accounts/servicePrincipals/$ID/credentials/secrets" --json '{"lifetime":"3600s"}' -o json |
    python3 -c "import sys,json; print(json.load(sys.stdin)['secret'])" > "$F"; chmod 600 "$F"
fi
WAREHOUSE_ID=$(databricks warehouses list -o json | python3 -c "import sys,json; print(json.load(sys.stdin)[0]['id'])") \
DATABRICKS_AUTH_TYPE=oauth-m2m DATABRICKS_CLIENT_ID="$APP" DATABRICKS_CLIENT_SECRET="$(cat "$F")" AS_ROLE=1 bash "$HERE/sql.sh" "$2"
