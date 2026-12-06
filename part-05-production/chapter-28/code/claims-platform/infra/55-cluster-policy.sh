#!/usr/bin/env bash
# Chapter 28: a cluster policy for the pipeline. The CI/CD identities can't create clusters in general (no
# "allow-cluster-create" entitlement); with CAN_USE on this policy they can create exactly one kind: a job cluster on
# Runtime 18 LTS, one Standard_D4ds_v5 node, single user, tagged for cost reporting, at most 2 DBU per hour.
set -euo pipefail
HERE="$(cd "$(dirname "$0")/.." && pwd)"; . "$HERE/ops/env.sh"; cd /tmp
NAME=claims-job-policy
DEF=$(python3 -c "import json; print(json.dumps(json.dumps({
  'cluster_type': {'type': 'fixed', 'value': 'job'},
  'spark_version': {'type': 'fixed', 'value': '18.x-scala2.13'},
  'node_type_id': {'type': 'fixed', 'value': 'Standard_D4ds_v5'},
  'num_workers': {'type': 'fixed', 'value': 0},
  'spark_conf.spark.databricks.cluster.profile': {'type': 'fixed', 'value': 'singleNode'},
  'data_security_mode': {'type': 'fixed', 'value': 'SINGLE_USER'},
  'azure_attributes.availability': {'type': 'fixed', 'value': 'ON_DEMAND_AZURE'},
  'custom_tags.ResourceClass': {'type': 'fixed', 'value': 'SingleNode'},
  'custom_tags.cost_center': {'type': 'fixed', 'value': 'claims-platform'},
  'dbus_per_hour': {'type': 'range', 'maxValue': 2}})))")
ID=$(databricks cluster-policies list -o json | python3 -c "import sys,json; print(next((p['policy_id'] for p in json.load(sys.stdin) if p['name']=='$NAME'), ''))")
if [ -z "$ID" ]; then ID=$(databricks cluster-policies create --json "{\"name\":\"$NAME\",\"definition\":$DEF}" -o json | python3 -c "import sys,json; print(json.load(sys.stdin)['policy_id'])"); echo "created policy $NAME ($ID)"
else databricks cluster-policies edit --json "{\"policy_id\":\"$ID\",\"name\":\"$NAME\",\"definition\":$DEF}"; echo "updated policy $NAME ($ID)"; fi
acl=$(grep '^claims-pipeline@' "$HERE/ops/roles.txt" | cut -d= -f2 | sort -u | sed 's/.*/{"service_principal_name":"&","permission_level":"CAN_USE"}/' | paste -sd,)
databricks permissions set cluster-policies "$ID" --json "{\"access_control_list\":[$acl]}" -o json | python3 -c "
import sys,json; ids={l.split('=')[1].strip(): ('claims-cicd-prod' if '@prod' in l else 'claims-cicd-nonprod') for l in open('$HERE/ops/roles.txt') if l.startswith('claims-pipeline@')}
for a in json.load(sys.stdin)['access_control_list']:
    who = a.get('service_principal_name') or a.get('group_name') or a.get('user_name'); print(f\"  {ids.get(who, who):20} {', '.join(p['permission_level'] for p in a['all_permissions'])}\")"
databricks cluster-policies get "$ID" -o json | python3 -c "import sys,json; d=json.loads(json.load(sys.stdin)['definition']); [print(f'  {k:46} {v}') for k,v in d.items()]"
