#!/usr/bin/env bash
# drift.sh <dev|prod> [--fix] : compares the grants Unity Catalog holds for the role identities with the grants the
# policy wants. Extra grants (given by hand, or left over from an older policy) are listed, and revoked with --fix.
# Applying the policy only ever adds; this is the half that takes away.
set -euo pipefail
ENV=${1:?dev or prod}; CAT=claims_$ENV; FIX=${2:-}; HERE="$(cd "$(dirname "$0")/.." && pwd)"; . "$HERE/ops/env.sh"
WANT=$(cd "$HERE" && sbt -Dsbt.color=false -error "runMain gov.Desired $CAT $ENV ops/roles.txt" </dev/null 2>/dev/null | grep '|' | sort -u)
# only objects that exist in this catalog (dev has no share schema: nothing to grant there yet)
SCHEMAS=$(COLS=s bash "$HERE/ops/sql.sh" "SELECT schema_name AS s FROM $CAT.information_schema.schemata" | tail -n +3 | head -n -1 | sed 's/ *$//')
WANT=$(echo "$WANT" | while IFS='|' read -r w p k o; do s=$(echo "$o" | cut -d. -f2); { [ "$o" = "$CAT" ] || grep -qx "$s" <<< "$SCHEMAS"; } && echo "$w|$p|$k|$o"; done || true)
IDS=$(grep -v '^claims-data-owner' "$HERE/ops/roles.txt" | grep -v '^#' | cut -d= -f2 | sort -u | sed "s/.*/'&'/" | paste -sd,)
Q="SELECT grantee AS g, privilege_type AS p, 'CATALOG' AS k, '$CAT' AS o FROM $CAT.information_schema.catalog_privileges WHERE grantee IN ($IDS) AND inherited_from = 'NONE'
 UNION ALL SELECT grantee, privilege_type, 'SCHEMA', '$CAT.' || schema_name FROM $CAT.information_schema.schema_privileges WHERE grantee IN ($IDS) AND inherited_from = 'NONE'
 UNION ALL SELECT grantee, privilege_type, 'TABLE', '$CAT.' || table_schema || '.' || table_name FROM $CAT.information_schema.table_privileges WHERE grantee IN ($IDS) AND inherited_from = 'NONE'
 UNION ALL SELECT grantee, privilege_type, 'VOLUME', '$CAT.' || volume_schema || '.' || volume_name FROM $CAT.information_schema.volume_privileges WHERE grantee IN ($IDS) AND inherited_from = 'NONE'"
HAVE=$(bash "$HERE/ops/sql.sh" "$Q" | tail -n +3 | head -n -1 |
  python3 -c "import sys,re; [print('|'.join([f[0], f[1].replace('_', ' '), f[2], f[3]])) for f in (re.split(r'\s{2,}', l.strip()) for l in sys.stdin) if len(f) == 4]" | sort -u)
EXTRA=$(comm -13 <(echo "$WANT") <(echo "$HAVE") || true); MISSING=$(comm -23 <(echo "$WANT") <(echo "$HAVE") || true)
name() { local l=$1; while IFS='=' read -r r id; do [ -n "$id" ] && l=${l//$id/${r%@*}}; done < <(grep -v '^#' "$HERE/ops/roles.txt"); echo "$l"; }
echo "$CAT: $(echo "$WANT" | grep -c .) grants wanted, $(echo "$HAVE" | grep -c .) held"
[ -n "$MISSING" ] && echo "$MISSING" | while read -r l; do echo "  missing  $(name "$l")"; done
[ -n "$EXTRA" ] && echo "$EXTRA" | while read -r l; do echo "  EXTRA    $(name "$l")"; done
[ -z "$EXTRA$MISSING" ] && echo "  no drift"
if [ "$FIX" = --fix ] && [ -n "$EXTRA" ]; then
  echo "$EXTRA" | while IFS='|' read -r who priv kind obj; do
    r=$(bash "$HERE/ops/sql.sh" "REVOKE $priv ON $kind $obj FROM \`$who\`" | tail -1); echo "  revoked  $(name "$who|$priv|$kind|$obj")  $r"
  done
fi
