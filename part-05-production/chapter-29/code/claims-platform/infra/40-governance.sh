#!/usr/bin/env bash
# Chapter 27, step 2: apply the governance policy (src/main/scala/gov/Policy.scala) to one environment.
# The policy is compiled to SQL by gov.Render, which refuses to print anything if a policy rule is broken.
# Every statement is idempotent. Statements for tables that don't exist in this catalog yet are skipped.
# Usage: infra/40-governance.sh dev|prod
set -euo pipefail
ENV=${1:?dev or prod}; CAT=claims_$ENV; HERE="$(cd "$(dirname "$0")/.." && pwd)"; . "$HERE/ops/env.sh"
export WAREHOUSE_ID=${WAREHOUSE_ID:-$(databricks warehouses list -o json | python3 -c "import sys,json; print(json.load(sys.stdin)[0]['id'])")}
SQLF=$(mktemp); (cd "$HERE" && sbt -Dsbt.color=false -error "runMain gov.Render $CAT $ENV ops/roles.txt" </dev/null 2>/dev/null) | grep -E '^(CREATE|ALTER|COMMENT|GRANT|REVOKE) ' > "$SQLF"
echo "policy rules: passed; $(wc -l < "$SQLF") statements for $CAT"
EXIST=$(COLS=t bash "$HERE/ops/sql.sh" "SELECT table_schema || '.' || table_name AS t FROM $CAT.information_schema.tables WHERE table_schema NOT IN ('information_schema')" | tail -n +3 | head -n -1 | sed 's/ *$//')
SCHEMAS=$(COLS=s bash "$HERE/ops/sql.sh" "SELECT schema_name AS s FROM $CAT.information_schema.schemata" | tail -n +3 | head -n -1 | sed 's/ *$//')
ok=0; skipped=0; failed=0
while IFS= read -r stmt; do
  t=$(echo "$stmt" | grep -oE "$CAT\.[a-z_]+\.[a-z_]+" | head -1 | sed "s/^$CAT\.//" || true)
  case "$stmt" in CREATE*|GRANT*) t="";; esac
  if [ -n "$t" ] && ! grep -qx "$t" <<< "$EXIST"; then skipped=$((skipped+1)); continue; fi
  sch=$(echo "$stmt" | grep -oE "ON SCHEMA $CAT\.[a-z_]+" | sed "s/.*\.//" || true)
  if [ -n "$sch" ] && [ "$sch" != gov ] && ! grep -qx "$sch" <<< "$SCHEMAS"; then skipped=$((skipped+1)); continue; fi
  r=$(bash "$HERE/ops/sql.sh" "$stmt" 2>&1 | tail -1 || true)
  if [ "$r" = "OK" ]; then ok=$((ok+1)); printf '  ok      %s\n' "${stmt:0:150}"; else failed=$((failed+1)); printf '  FAILED  %s\n          %s\n' "${stmt:0:150}" "${r:0:300}"; fi
done < "$SQLF"
echo "$CAT: $ok statements applied, $skipped skipped (table or schema not in this catalog), $failed failed"; rm -f "$SQLF"
echo "== drift: grants held but no longer in the policy (revoke with ops/drift.sh $ENV --fix)"
bash "$HERE/ops/drift.sh" "$ENV"
[ "$failed" = 0 ]
