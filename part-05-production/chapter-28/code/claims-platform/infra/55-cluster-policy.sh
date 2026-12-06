#!/usr/bin/env bash
# Chapter 28: a cluster policy for the pipeline. The CI/CD identities can't create clusters in general (no
# "allow-cluster-create" entitlement); with CAN_USE on this policy they can create exactly one kind: a job cluster on
# Runtime 18 LTS, one Standard_D4ds_v5 node, single user, tagged for cost reporting, at most 2 DBU per hour.
set -euo pipefail
HERE="$(cd "$(dirname "$0")/.." && pwd)"; . "$HERE/ops/env.sh"; cd /tmp
NAME=claims-job-policy
DEF=$(jq -n -c '{
  cluster_type: {type: "fixed", value: "job"},
  spark_version: {type: "fixed", value: "18.x-scala2.13"},
  node_type_id: {type: "fixed", value: "Standard_D4ds_v5"},
  num_workers: {type: "fixed", value: 0},
  "spark_conf.spark.databricks.cluster.profile": {type: "fixed", value: "singleNode"},
  data_security_mode: {type: "fixed", value: "SINGLE_USER"},
  "azure_attributes.availability": {type: "fixed", value: "ON_DEMAND_AZURE"},
  "custom_tags.ResourceClass": {type: "fixed", value: "SingleNode"},
  "custom_tags.cost_center": {type: "fixed", value: "claims-platform"},
  dbus_per_hour: {type: "range", maxValue: 2}} | tojson')     # the API wants the definition as a JSON string
ID=$(databricks cluster-policies list -o json | jq -r --arg n "$NAME" 'map(select(.name == $n)) | .[0].policy_id // ""')
if [ -z "$ID" ]; then ID=$(databricks cluster-policies create --json "{\"name\":\"$NAME\",\"definition\":$DEF}" -o json | jq -r '.policy_id'); echo "created policy $NAME ($ID)"
else databricks cluster-policies edit --json "{\"policy_id\":\"$ID\",\"name\":\"$NAME\",\"definition\":$DEF}"; echo "updated policy $NAME ($ID)"; fi
acl=$(grep '^claims-pipeline@' "$HERE/ops/roles.txt" | cut -d= -f2 | sort -u | sed 's/.*/{"service_principal_name":"&","permission_level":"CAN_USE"}/' | paste -sd,)
databricks permissions set cluster-policies "$ID" --json "{\"access_control_list\":[$acl]}" -o json |
  jq -r '.access_control_list[] | "  \(.service_principal_name // .group_name // .user_name)\t\([.all_permissions[].permission_level] | join(", "))"' | "$HERE/ops/names.sh" | expand -t 23
databricks cluster-policies get "$ID" -o json | jq -r '.definition | fromjson | to_entries[] | "  \(.key)\t\(.value | tojson)"' | expand -t 49
