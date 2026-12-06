#!/usr/bin/env bash
# Chapter 27, step 5: retention. Keep data as long as the policy says, and no longer.
#  - raw landing files: to the Cool tier after 30 days, deleted after 7 years (claims records) by a lifecycle rule;
#  - quarantined rows: 90 days (the table's 'retention' tag), deleted by a scheduled statement (shown here as a dry run);
#  - Delta: old table versions and removed files are kept 30 and 7 days (time travel), then VACUUM removes the files.
set -euo pipefail
HERE="$(cd "$(dirname "$0")/.." && pwd)"; . "$HERE/ops/env.sh"; SA=${STORAGE_ACCOUNT:-stscalacourse1a4668}
echo "== lifecycle rule on the landing container"
az storage account management-policy create --account-name "$SA" -g "$AZURE_RESOURCE_GROUP" --policy '{"rules":[{"name":"landing-claims-7-years","enabled":true,"type":"Lifecycle",
  "definition":{"filters":{"blobTypes":["blockBlob"],"prefixMatch":["landing/claims/"]},
  "actions":{"baseBlob":{"tierToCool":{"daysAfterModificationGreaterThan":30},"delete":{"daysAfterModificationGreaterThan":2555}}}}}]}' -o none
az storage account management-policy show --account-name "$SA" -g "$AZURE_RESOURCE_GROUP" --query "policy.rules[].{rule:name, prefix:join(',', definition.filters.prefixMatch), cool_after_days:definition.actions.baseBlob.tierToCool.daysAfterModificationGreaterThan, delete_after_days:definition.actions.baseBlob.delete.daysAfterModificationGreaterThan}" -o table
echo "== quarantine: rows older than 90 days (dry run: count only; the scheduled job runs the DELETE)"
bash "$HERE/ops/sql.sh" "SELECT count(*) AS rows_due, min(load_day) AS oldest_load_day, current_date() - INTERVAL 90 DAYS AS cutoff FROM claims_prod.silver.claims_quarantine WHERE load_day < current_date() - INTERVAL 90 DAYS"
echo "== Delta time travel window and VACUUM (dry run lists the files it would delete)"
COLS=key,value bash "$HERE/ops/sql.sh" "SHOW TBLPROPERTIES claims_prod.silver.claims" | grep -E "^key|^---|Retention"
bash "$HERE/ops/sql.sh" "VACUUM claims_prod.silver.claims DRY RUN" | tail -4
