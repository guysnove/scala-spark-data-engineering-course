# A data quality check failed (`mean_amount`, `quarantine_rate`, `reconciliation`)

The job may have loaded the data. **Assume it's wrong until you know otherwise.**

1. **Contain.** Tell the data's users that the day's numbers are suspect.
2. **Compare the day with the days before.** In `ops.health`: observed vs. threshold. Then look at the raw rows:
   `SELECT load_day, avg(try_cast(amount AS DOUBLE)), count(*) FROM claims_<env>.bronze.claims_raw GROUP BY 1 ORDER BY 1`
   and, for quarantine: `SELECT issue, count(*) FROM claims_<env>.silver.claims_quarantine LATERAL VIEW explode(issues) AS issue WHERE load_day = '<day>' GROUP BY 1`
3. **Find the root cause.** Usually upstream: a changed format, a partial file, a new code. Ask *why* until you reach something you can fix.
4. **Recover the data.** Re-running with a corrected file isn't enough when silver already holds the bad rows: the merge keeps
   a row unless the new one has a higher version or a later update time. So:
   1. Find the silver version before the bad load: `DESCRIBE HISTORY claims_<env>.silver.claims`.
   2. Restore it (needs the table owner, `claims-data-owner`): `RESTORE TABLE claims_<env>.silver.claims TO VERSION AS OF <v>`.
   3. Land the corrected file and run the day again. Bronze, quarantine and gold are rebuilt by the run itself.
5. **Verify.** Every check OK for the day; spot-check the amounts.
6. **Write the incident report**, with actions that stop this kind of error from reaching silver.
