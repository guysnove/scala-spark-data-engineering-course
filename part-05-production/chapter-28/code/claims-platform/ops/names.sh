#!/usr/bin/env bash
# names.sh : a filter that replaces application ids with readable names, from ops/roles.txt.
# The pipeline principals are shown as their identities: claims-cicd-nonprod (dev, qa) and claims-cicd-prod.
# Example: databricks secrets list-acls claims -o json | jq -r '.[] | "\(.principal) \(.permission)"' | ops/names.sh
R="$(cd "$(dirname "$0")" && pwd)/roles.txt"
sed "$(grep -v '^#' "$R" | grep '=' | awk -F= '{ n = $1; if (n ~ /^claims-pipeline@(dev|qa)$/) n = "claims-cicd-nonprod"; else if (n == "claims-pipeline@prod") n = "claims-cicd-prod"; printf "s/%s/%s/g;", $2, n }')"
