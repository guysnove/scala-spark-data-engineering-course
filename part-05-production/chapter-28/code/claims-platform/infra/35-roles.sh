#!/usr/bin/env bash
# Chapter 27, step 1: one identity per role. In a company each role is an Entra ID group synced to the Databricks account
# (SCIM), and people are added to it. Creating account-level groups needs an account admin, and our deploy identity is
# deliberately not one, so here each role has one stand-in service principal, created in the workspace (which also
# registers it in the account, so Unity Catalog can grant to it). Idempotent. Writes ops/roles.txt (application ids: not secrets).
set -euo pipefail
HERE="$(cd "$(dirname "$0")/.." && pwd)"; . "$HERE/ops/env.sh"
WH=$(databricks warehouses list -o json | python3 -c "import sys,json; print(json.load(sys.stdin)[0]['id'])")
OUT="$HERE/ops/roles.txt"; echo "claims-data-owner=$ARM_CLIENT_ID" > "$OUT"
for role in claims-engineer claims-analyst claims-auditor; do
  sp=$(databricks service-principals list --filter "displayName eq '$role'" -o json | python3 -c "import sys,json; d=json.load(sys.stdin); print(d[0]['id'], d[0]['applicationId']) if d else print('')")
  if [ -z "$sp" ]; then
    sp=$(databricks service-principals create --display-name "$role" -o json | python3 -c "import sys,json; d=json.load(sys.stdin); print(d['id'], d['applicationId'])"); state=created
  else state=exists; fi
  read -r id app <<< "$sp"
  # entitlement: may use Databricks SQL (and nothing else: no cluster creation, no workspace admin)
  databricks service-principals patch "$id" --json '{"schemas":["urn:ietf:params:scim:api:messages:2.0:PatchOp"],"Operations":[{"op":"add","path":"entitlements","value":[{"value":"databricks-sql-access"}]}]}' >/dev/null
  echo "$role=$app" >> "$OUT"; printf '%-16s %-8s application id %s\n' "$role" "$state" "$app"
done
echo "== warehouse permission: CAN_USE for each role (run queries; not manage or stop it)"
acl=$(python3 -c "import sys; print(','.join('{\"service_principal_name\":\"%s\",\"permission_level\":\"CAN_USE\"}' % l.split('=')[1].strip() for l in open('$OUT') if not l.startswith('claims-data-owner')))")
databricks permissions update warehouses "$WH" --json "{\"access_control_list\":[${acl}]}" -o json | python3 -c "
import sys,json; ids={l.split('=')[1].strip(): l.split('=')[0] for l in open('$OUT')}
for a in json.load(sys.stdin)['access_control_list']:
    who = a.get('service_principal_name') or a.get('user_name') or a.get('group_name')
    print(f\"  {ids.get(who, who):18} {', '.join(p['permission_level'] for p in a['all_permissions'])}\")"
