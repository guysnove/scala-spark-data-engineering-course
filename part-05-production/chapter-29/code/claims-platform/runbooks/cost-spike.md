# The bill is higher than expected

1. `ops/cost.sh <from> <to> rg` and `ops/cost.sh <from> <to> managed`: cost by service (Databricks DBUs, VMs, storage).
   Costs appear 8 to 24 hours after use.
2. **Anything still running?** `databricks clusters list` (expect `TERMINATED`) and `databricks warehouses list` (expect `STOPPED`).
3. **Which jobs ran?** `databricks jobs list-runs --limit 25`. Every cluster carries the tags `cost_center` and `environment`.
4. **Compare with the plan**: about $0.09 per pipeline run (one Standard_D4ds_v5 node for about 10 minutes, plus DBUs).
