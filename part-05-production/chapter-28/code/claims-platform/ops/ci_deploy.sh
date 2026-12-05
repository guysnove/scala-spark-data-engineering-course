#!/usr/bin/env bash
# ci_deploy.sh <dev|qa|prod> <version> : what CI does for one environment, in order. Any failing step stops it.
#   1. validate the bundle   2. show the plan   3. deploy   4. run the pipeline job   5. check the result
set -euo pipefail
T=$1; V=$2; HERE="$(cd "$(dirname "$0")/.." && pwd)"; cd "$HERE"; . ops/env.sh
echo "::group::validate ($T, $V)"; databricks bundle validate -t "$T" --var version="$V"; echo "::endgroup::"
echo "::group::plan";            databricks bundle plan -t "$T" --var version="$V";     echo "::endgroup::"
echo "::group::deploy";          databricks bundle deploy -t "$T" --var version="$V";   echo "::endgroup::"
JOB=$(databricks bundle summary -t "$T" --var version="$V" -o json | python3 -c "import sys,json; print(json.load(sys.stdin)['resources']['jobs']['claims_pipeline']['id'])")
echo "== running job $JOB (claims-platform-$T)"
RUN=$(cd /tmp && databricks jobs run-now "$JOB" --no-wait -o json | python3 -c "import sys,json; print(json.load(sys.stdin)['run_id'])")
echo "run $RUN"; [ -n "${GITHUB_OUTPUT:-}" ] && echo "run_id=$RUN" >> "$GITHUB_OUTPUT"
while true; do
  s=$(cd /tmp && databricks jobs get-run "$RUN" -o json | python3 -c "import sys,json; r=json.load(sys.stdin)['state']; print(r['life_cycle_state'], r.get('result_state',''))")
  case "$s" in TERMINATED*|INTERNAL_ERROR*|SKIPPED*) break;; esac; sleep 30
done
echo "run $RUN: $s"
bash ops/validate_deploy.sh "$T" "$V" "$RUN"
