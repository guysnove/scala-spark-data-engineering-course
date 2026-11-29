# claims-warehouse (Chapter 14)

Run `sbt "runMain dw.MakeSource"` first. It creates synthetic source data, with no real patients, providers or codes:
- `data/source/`: 8 CSV exports;
- `data/extract/`: a flat extract.

Run programs one at a time: the local Hive metastore (`metastore_db/`) allows one Spark session.

| Name | Topic |
|---|---|
| Normalization | redundancy, an update anomaly, 3NF decomposition, denormalising |
| Keys | PK/FK checks; PRIMARY KEY not supported here; IDENTITY and hash keys |
| AdvancedSql | GROUPING SETS, INTERSECT/EXCEPT/UNION, percentiles, gaps and islands, EXISTS |
| ScdDemo | SCD Type 1 and Type 2 on three members, a re-run, as-of lookups |
| ClaimsWarehouse `dims` · `scd` · `facts` · `marts` · `report` | **the practical project**: a star schema with Type 2 members, three fact tables, two marts |
| Performance | source vs star vs mart; broadcast joins; star vs snowflake; ZORDER for data skipping |

`Scd.scala` contains reusable `type1` and `type2` functions (MERGE on Delta tables).
