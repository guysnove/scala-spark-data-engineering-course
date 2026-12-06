#!/usr/bin/env bash
# Chapter 27, step 1: one identity per role. In a company each role is an Entra ID group synced to the Databricks account
# (SCIM), and people are added to it. Creating account-level groups needs an account admin, and our deploy identity is
# deliberately not one, so here each role has one stand-in service principal, created in the workspace (which also
# registers it in the account, so Unity Catalog can grant to it). Idempotent. Writes ops/roles.txt (application ids: not secrets).
set -euo pipefail
HERE="$(cd "$(dirname "$0")/.." && pwd)"; . "$HERE/ops/env.sh"
WH=$(databricks warehouses list -o json | jq -r '.[0].id')
OUT="$HERE/ops/roles.txt"; touch "$OUT"
setrole() { grep -v "^$1=" "$OUT" > "$OUT.tmp" || true; echo "$1=$2" >> "$OUT.tmp"; sort -o "$OUT" "$OUT.tmp"; rm -f "$OUT.tmp"; }   # other lines are kept
setrole claims-data-owner "$ARM_CLIENT_ID"
for role in claims-engineer claims-analyst claims-auditor; do
  sp=$(databricks service-principals list --filter "displayName eq '$role'" -o json | jq -r 'if length > 0 then "\(.[0].id) \(.[0].applicationId)" else "" end')
  if [ -z "$sp" ]; then
    sp=$(databricks service-principals create --display-name "$role" -o json | jq -r '"\(.id) \(.applicationId)"'); state=created
  else state=exists; fi
  read -r id app <<< "$sp"
  # entitlement: may use Databricks SQL (and nothing else: no cluster creation, no workspace admin)
  databricks service-principals patch "$id" --json '{"schemas":["urn:ietf:params:scim:api:messages:2.0:PatchOp"],"Operations":[{"op":"add","path":"entitlements","value":[{"value":"databricks-sql-access"}]}]}' >/dev/null
  setrole "$role" "$app"; printf '%-16s %-8s application id %s\n' "$role" "$state" "$app"
done
echo "== warehouse permission: CAN_USE for each role (run queries; not manage or stop it)"
acl=$(grep -v '^claims-data-owner' "$OUT" | grep -v '^claims-pipeline' | cut -d= -f2 | jq -R '{service_principal_name: ., permission_level: "CAN_USE"}' | jq -s -c .)
databricks permissions update warehouses "$WH" --json "{\"access_control_list\": $acl}" -o json |
  jq -r '.access_control_list[] | "\(.service_principal_name // .user_name // .group_name)\t\([.all_permissions[].permission_level] | join(", "))"' | "$HERE/ops/names.sh" | expand -t 22 | sed 's/^/  /'
