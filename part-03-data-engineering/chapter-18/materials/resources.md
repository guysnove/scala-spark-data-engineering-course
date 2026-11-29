# Chapter 18 — References

## Delta Lake
- MERGE (upsert), including conditional updates and schema evolution: https://docs.delta.io/delta-update/
- Schema evolution (`mergeSchema`, `autoMerge`): https://docs.delta.io/delta-batch/
- Table utilities (`DESCRIBE HISTORY`, `DESCRIBE DETAIL`, `VACUUM`, `RESTORE`): https://docs.delta.io/delta-utility/
- Optimizations (`OPTIMIZE`, Z-ordering): see "Optimizations" in https://docs.delta.io/
- Change Data Feed: https://docs.delta.io/delta-change-data-feed/

## Change data capture
- Debezium documentation (log-based CDC, event structure, at-least-once delivery): https://debezium.io/documentation/

## Spark
- Window functions (`row_number`, `lead`): https://spark.apache.org/docs/latest/sql-ref-syntax-qry-select-window.html

## Case study
- FCA, "TSB fined £48.65m for operational resilience failings" (20 December 2022): https://www.fca.org.uk/news/press-releases/tsb-fined-48m-operational-resilience-failings
- Bank of England (PRA), "TSB fined for operational resilience failings" (December 2022): https://www.bankofengland.co.uk/news/2022/december/tsb-fined-for-operational-resilience-failings
