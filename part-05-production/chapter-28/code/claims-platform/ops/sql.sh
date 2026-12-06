#!/usr/bin/env bash
# sql.sh "<statement>" : runs one SQL statement on the course SQL warehouse (Statement Execution API) and prints a table.
# COLS=a,b,c sql.sh "..." shows only those columns. Uses the Databricks CLI and jq (JSON on the command line).
if [ -z "${AS_ROLE:-}" ]; then . "$(dirname "$0")/env.sh"; fi      # sql_as.sh sets its own identity
cd /tmp      # not inside the bundle folder: the CLI would load databricks.yml
WH=${WAREHOUSE_ID:-$(databricks warehouses list -o json | jq -r '.[0].id')}
BODY=$(jq -n --arg s "$1" --arg w "$WH" '{statement: $s, warehouse_id: $w, wait_timeout: "50s", on_wait_timeout: "CONTINUE", format: "JSON_ARRAY", disposition: "INLINE"}')
R=$(databricks api post /api/2.0/sql/statements --json "$BODY")
while [[ "$(jq -r '.status.state' <<< "$R")" =~ ^(PENDING|RUNNING)$ ]]; do
  sleep 3; R=$(databricks api get "/api/2.0/sql/statements/$(jq -r '.statement_id' <<< "$R")")
done
if [ "$(jq -r '.status.state' <<< "$R")" != SUCCEEDED ]; then echo "FAILED: $(jq -r '.status.error.message // ""' <<< "$R" | head -c 600)"; exit 1; fi
if [ "$(jq -r '.manifest.schema.columns // empty | length' <<< "$R")" = "" ]; then echo OK; exit 0; fi
jq -r --arg keep "${COLS:-}" '
  [.manifest.schema.columns[].name] as $cols
  | (if $keep == "" then $cols else ($keep | split(",")) end) as $show
  | [$show[] as $c | ($cols | index($c))] as $idx
  | ($show | @tsv), ([$show[] | "-"] | @tsv),
    ((.result.data_array // [])[] | [ .[$idx[]] | if . == null then "null" else tostring end ] | @tsv)' <<< "$R" |
  awk -F'\t' '{ for (i = 1; i <= NF; i++) { c[NR, i] = $i; if (length($i) > w[i]) w[i] = length($i) } n = NR; m = (NF > m ? NF : m) }
    END { for (r = 1; r <= n; r++) { line = ""; for (i = 1; i <= m; i++) { v = (r == 2) ? sprintf("%*s", w[i], "") : c[r, i]
          if (r == 2) gsub(/ /, "-", v); line = line (i > 1 ? "  " : "") sprintf("%-*s", w[i], v) } sub(/ +$/, "", line); print line }
          rows = n - 2; printf "(%d row%s)\n", rows, (rows == 1 ? "" : "s") }'
