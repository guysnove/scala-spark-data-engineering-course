#!/usr/bin/env bash
# validate_deploy.sh <dev|qa|prod> <version> <run_id> : after a deployment, check that what runs is what we released and
# that it produced the known answer. The input is the course's fixed synthetic files, so the output is known exactly:
# 3 days, every row reconciled (valid + quarantined = read), 742,290 claims in silver and 68,370 rows in gold.
# Exit code 1 (and the deployment stops) on any failed check.
set -uo pipefail
ENV=$1; VERSION=$2; RUN=$3; CAT=claims_$ENV; HERE="$(cd "$(dirname "$0")/.." && pwd)"; . "$HERE/ops/env.sh"
fail=0; check() { if [ "$2" = "$3" ]; then printf '  ok    %-44s %s\n' "$1" "$2"; else printf '  FAIL  %-44s got %s, expected %s\n' "$1" "$2" "$3"; fail=1; fi; }
q() { bash "$HERE/ops/sql.sh" "$1" | sed -n 3p | sed 's/ *$//'; }
echo "== deployment check: $CAT, version $VERSION, job run $RUN"
cd /tmp
JOB=$(databricks jobs get-run "$RUN" -o json | python3 -c "import sys,json; r=json.load(sys.stdin); print(r['job_id'], r['state'].get('result_state'))")
check "job run result" "${JOB#* }" "SUCCESS"
check "job version tag" "$(databricks jobs get "${JOB% *}" -o json | python3 -c "import sys,json; print(json.load(sys.stdin)['settings']['tags'].get('version'))")" "$VERSION"
check "JAR the job runs" "$(databricks jobs get "${JOB% *}" -o json | python3 -c "import sys,json; s=json.load(sys.stdin)['settings']; print(s['tasks'][0]['libraries'][0]['jar'].rsplit('/',1)[1])")" "claims-platform-$VERSION.jar"
check "days loaded by this run" "$(q "SELECT count(DISTINCT day) FROM $CAT.ops.run_log WHERE run_id LIKE '$RUN-%'")" "3"
check "days that don't reconcile" "$(q "SELECT count(*) FROM $CAT.ops.run_log WHERE run_id LIKE '$RUN-%' AND valid + quarantined <> read")" "0"
check "silver claims after day 3" "$(q "SELECT silver_rows FROM $CAT.ops.run_log WHERE run_id = '$RUN-day_3'")" "742290"
check "gold rows after day 3" "$(q "SELECT gold_rows FROM $CAT.ops.run_log WHERE run_id = '$RUN-day_3'")" "68370"
[ $fail = 0 ] && echo "deployment check passed" || echo "deployment check FAILED"
exit $fail
