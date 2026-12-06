#!/usr/bin/env bash
# cost.sh [from] [to] [scope] [view] : what Azure billed, from Azure Cost Management (actual cost, USD).
#   view: services (default: by service), meters (Azure Databricks only, by meter: which kind of DBU), daily (by day)
#   scope: rg (the course resource group: storage, Key Vault, Databricks DBUs), managed (the Databricks managed resource
#   group: the cluster VMs and their disks), or sub (the whole subscription; needs Cost Management Reader there).
# Usage costs appear 8-24 hours after use, so today's runs are not in today's numbers yet.
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"; . "$HERE/env.sh"
FROM=${1:-2026-11-01}; TO=${2:-$(date -u +%F)}; SCOPE=${3:-rg}; VIEW=${4:-services}; SUB=/subscriptions/$AZURE_SUBSCRIPTION_ID
case $SCOPE in
  rg) S=$SUB/resourceGroups/rg-scala-spark-course ;;
  managed) S=$SUB/resourceGroups/rg-scala-spark-course-dbx-managed ;;
  sub) S=$SUB ;;
esac
q() {   # q <granularity> <group-by dimension or ""> <only Azure Databricks: yes|no>
  local grp=""; [ -n "$2" ] && grp=",\"grouping\":[{\"type\":\"Dimension\",\"name\":\"$2\"}]"
  local flt=""; [ "$3" = yes ] && flt=",\"filter\":{\"dimensions\":{\"name\":\"MeterCategory\",\"operator\":\"In\",\"values\":[\"Azure Databricks\"]}}"
  az rest --method post --url "https://management.azure.com$S/providers/Microsoft.CostManagement/query?api-version=2023-11-01" \
    --body "{\"type\":\"ActualCost\",\"timeframe\":\"Custom\",\"timePeriod\":{\"from\":\"$FROM\",\"to\":\"$TO\"},\"dataset\":{\"granularity\":\"$1\",\"aggregation\":{\"cost\":{\"name\":\"Cost\",\"function\":\"Sum\"},\"qty\":{\"name\":\"UsageQuantity\",\"function\":\"Sum\"}}$grp$flt}}" -o json; }
money='def m: (.*100|round/100|tostring) as $s | "$" + $s;'
echo "Azure actual cost, $FROM to $TO, scope: ${S#$SUB}, view: $VIEW"
case $VIEW in
  services) q None MeterCategory no | jq -r "$money"' .properties.rows | sort_by(-.[0]) | (.[] | select(.[0] > 0.0001) | "  \(.[2] | .+" "*(30-length))\(.[0]|m)"), "  total                         \([.[][0]] | add // 0 | m)"' ;;
  meters)   q None Meter yes | jq -r "$money"' .properties.rows | sort_by(-.[0]) | (.[] | "  \(.[2] | .+" "*(42-length))\(.[1]*100|round/100|tostring|.+" DBU"|.+" "*(12-length))\(.[0]|m)"), "  total Azure Databricks                     \([.[][1]]|add*100|round/100) DBU   \([.[][0]] | add // 0 | m)"' ;;
  daily)    q Daily "" yes | jq -r "$money"' .properties.rows | sort_by(.[2]) | .[] | "  \(.[2]|tostring|.[0:4]+"-"+.[4:6]+"-"+.[6:8])  \(.[0]|m)"' ;;
esac
