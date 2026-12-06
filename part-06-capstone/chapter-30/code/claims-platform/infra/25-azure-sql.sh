#!/usr/bin/env bash
# Chapter 26, step 3: Azure SQL Database (free offer) to publish gold for applications, over JDBC.
#  - logical server with a SQL login whose password is generated here and never printed;
#  - the password goes to (a) a git-ignored file for the operator, (b) a Databricks secret scope for the job;
#  - database on the free offer: serverless General Purpose, and it PAUSES (no charge) if the monthly free amount runs out;
#  - region: SQL_LOCATION, default AZURE_LOCATION (new subscriptions are sometimes refused in busy regions);
#  - firewall: only "Allow Azure services" (0.0.0.0), so Databricks compute in Azure can connect; no internet-wide rule.
set -euo pipefail
: "${AZURE_SUBSCRIPTION_ID:?}" "${AZURE_RESOURCE_GROUP:?}" "${AZURE_LOCATION:?}"
SQL_LOCATION=${SQL_LOCATION:-$AZURE_LOCATION}
SERVER=sql-scala-course-$(echo "$AZURE_SUBSCRIPTION_ID" | cut -c1-6)-$SQL_LOCATION; DB=claims; ADMIN=claimsadmin
SECRETS=${SQL_ENV_FILE:-$(dirname "$0")/../ops/sql.env}

if [ ! -f "$SECRETS" ]; then
  PW="Cc1!$(python3 -c 'import secrets,string; print("".join(secrets.choice(string.ascii_letters+string.digits) for _ in range(28)))')"
  umask 077; printf 'SQL_PASSWORD=%s\n' "$PW" > "$SECRETS"
fi
set -a; . "$SECRETS"; set +a
( umask 077; printf 'SQL_SERVER=%s\nSQL_DATABASE=%s\nSQL_USER=%s\nSQL_PASSWORD=%s\n' "$SERVER" "$DB" "$ADMIN" "$SQL_PASSWORD" > "$SECRETS" )

echo "== server $SERVER"
az sql server show -g "$AZURE_RESOURCE_GROUP" -n "$SERVER" -o none 2>/dev/null ||
  az sql server create -g "$AZURE_RESOURCE_GROUP" -n "$SERVER" -l "$SQL_LOCATION" -u "$ADMIN" -p "$SQL_PASSWORD" --minimal-tls-version 1.2 -o none
az sql server firewall-rule create -g "$AZURE_RESOURCE_GROUP" -s "$SERVER" -n AllowAzureServices --start-ip-address 0.0.0.0 --end-ip-address 0.0.0.0 -o none
az sql server firewall-rule list -g "$AZURE_RESOURCE_GROUP" -s "$SERVER" --query "[].{rule:name, from:startIpAddress, to:endIpAddress}" -o table

echo "== database $DB (free offer)"
az sql db show -g "$AZURE_RESOURCE_GROUP" -s "$SERVER" -n "$DB" -o none 2>/dev/null ||
  az sql db create -g "$AZURE_RESOURCE_GROUP" -s "$SERVER" -n "$DB" --edition GeneralPurpose --compute-model Serverless --family Gen5 --capacity 2 \
    --use-free-limit true --free-limit-exhaustion-behavior AutoPause --backup-storage-redundancy Local -o none
az sql db show -g "$AZURE_RESOURCE_GROUP" -s "$SERVER" -n "$DB" --query "{db:name, sku:currentSku.name, free:useFreeLimit, whenFreeUsedUp:freeLimitExhaustionBehavior, autoPauseMin:autoPauseDelay}" -o table

echo "== the password, as a Databricks secret (scope 'claims', key 'sql-password')"
databricks secrets create-scope claims >/dev/null 2>&1 || true
printf '%s' "$SQL_PASSWORD" | databricks secrets put-secret claims sql-password
databricks secrets list-secrets claims -o json | python3 -c "import sys,json; [print('secret', s['key'], '(value never shown)') for s in json.load(sys.stdin)]"
