#!/usr/bin/env bash
# runjob.sh <job_id> <label> : runs a job now, follows task states, prints the final state and timings.
. "$(dirname "$0")/env.sh"
RUN=$(databricks jobs run-now "$1" --no-wait -o json | python3 -c "import sys,json; print(json.load(sys.stdin)['run_id'])"); echo "$2 run $RUN"
prev=""; while true; do
  s=$(databricks jobs get-run "$RUN" -o json | python3 -c "
import sys,json; r=json.load(sys.stdin)
print(r['state']['life_cycle_state'], r['state'].get('result_state',''), ' '.join(f\"{t['task_key']}={t['state'].get('result_state', t['state']['life_cycle_state'])[:4]}\" for t in r['tasks']))")
  [ "$s" != "$prev" ] && echo "$(date +%T) $s"; prev=$s
  echo "$s" | grep -qE "^(TERMINATED|INTERNAL_ERROR|SKIPPED)" && break; sleep 20
done
databricks jobs get-run "$RUN" -o json | python3 -c "
import sys,json; r=json.load(sys.stdin)
for t in r['tasks']: print(f\"  {t['task_key']:16} setup {t.get('setup_duration',0)/1000:6.0f} s   run {t.get('execution_duration',0)/1000:6.0f} s   {t['state'].get('result_state','')}\")"
