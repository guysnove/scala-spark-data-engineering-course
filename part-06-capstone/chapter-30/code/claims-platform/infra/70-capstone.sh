#!/usr/bin/env bash
# Chapter 30: prepare one environment for claims-platform 2.0.0, as the deploy identity (owner of the tables):
#  1. the observability tables (Chapter 29) and the capstone's tables and bronze columns (infra/sql/70-capstone.sql)
#  2. READ on the "claims" secret scope for the environment's CI/CD identity (the job reads the Azure SQL password)
# Usage: infra/70-capstone.sh dev|qa|prod      Safe to re-run.
set -euo pipefail
HERE="$(cd "$(dirname "$0")/.." && pwd)"; . "$HERE/ops/env.sh"
ENV=${1:?dev, qa or prod}; CAT=claims_$ENV
bash "$HERE/infra/60-observability.sh" "$ENV" | grep -v "^\(database\|-\|ops \|(\)" || true
python3 - "$HERE/infra/sql/70-capstone.sql" "$CAT" <<'P' | while IFS= read -r -d $'\0' stmt; do
import sys, re
sql = re.sub(r"--[^\n]*", "", open(sys.argv[1]).read()).replace("${catalog}", sys.argv[2])
for s in [x.strip() for x in sql.split(";") if x.strip()]: sys.stdout.write(s + "\0")
P
  what=$(echo "$stmt" | head -1 | cut -c1-90); out=$(bash "$HERE/ops/sql.sh" "$stmt" 2>&1 || true)
  case "$out" in *FIELD_ALREADY_EXISTS*|*already\ exists*) echo "-- $what: already done";; OK*) echo "-- $what: OK";; *) echo "-- $what:"; echo "$out";; esac
done
SP=$(grep "^claims-pipeline@$ENV=" "$HERE/ops/roles.txt" | cut -d= -f2)
(cd /tmp && databricks secrets put-acl claims "$SP" READ) && echo "-- secret scope claims: READ for claims-pipeline@$ENV ($SP)"
bash "$HERE/ops/sql.sh" "SHOW TABLES IN $CAT.silver"
