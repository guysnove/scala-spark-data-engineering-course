# A run is slow (`duration` WARNING, or marked unhealthy)

1. **Which step?** `ops.stage_metrics` for the run: executor time, shuffle and spill per phase. Compare with an earlier day.
2. **Common causes**: more data (check `volume`); disk spill (the step needs more memory); a new shuffle (a code change;
   the performance-budget tests should catch it); cluster start-up (time before the first task, not in the stage metrics).
3. **Was there a deployment?** `ls /Volumes/claims_<env>/ops/logs/deployments/`: compare the timing before and after the version changed.
4. **Fix**: roll back if a release caused it; otherwise tune and test the change, and update the SLO only if the slower time is accepted.
