#!/usr/bin/env bash
# Chapter 29: create the observability tables in one environment's catalog (as the deploy identity, which owns them).
# Usage: infra/60-observability.sh dev|qa|prod
set -euo pipefail
HERE="$(cd "$(dirname "$0")/.." && pwd)"; . "$HERE/ops/env.sh"
ENV=${1:?dev, qa or prod}; CAT=claims_$ENV
# one statement at a time (the Statement Execution API runs one per call)
python3 - "$HERE/infra/sql/60-observability.sql" "$CAT" <<'P' | while IFS= read -r -d $'\0' stmt; do echo "-- $(echo "$stmt" | grep -o 'TABLE IF NOT EXISTS [^ ]*')"; bash "$HERE/ops/sql.sh" "$stmt"; done
import sys, re
sql = re.sub(r"--[^\n]*", "", open(sys.argv[1]).read()).replace("${catalog}", sys.argv[2])
for s in [x.strip() for x in sql.split(";") if x.strip()]: sys.stdout.write(s + "\0")
P
bash "$HERE/ops/sql.sh" "SHOW TABLES IN $CAT.ops"
