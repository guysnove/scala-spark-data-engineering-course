# Chapter 14 Workbook — Advanced SQL, Data Modeling and Data Warehousing

- **Video:** `Chapter_14_Advanced_SQL_Data_Modeling_and_Data_Warehousing.mp4`
- **Code:** `code/claims-warehouse`:
  - run programs with `sbt "runMain dw.<Name>"`;
  - start with `MakeSource`;
  - the project is `ClaimsWarehouse` (`dims`, `scd`, `facts`, `marts`, `report`).
- **Versions:** Spark 4.2.1 + spark-hive (a local metastore) + Delta Lake 4.4.1, Scala 2.13.18, Java 21.
- **Data:** a synthetic claims system. "Member N", "Clinic N" and made-up codes (DX-RES-01, PR-017). No real patient data.

## Learning objectives
- Relational design: primary and foreign keys; normalisation (1NF–3NF); denormalisation.
- Advanced SQL:
  - GROUPING SETS, ROLLUP and CUBE;
  - set operations;
  - percentiles;
  - gaps and islands;
  - correlated EXISTS;
  - CTEs and windows.
- Warehouse fundamentals: OLTP vs OLAP; data marts; Kimball vs Inmon vs Data Vault.
- Dimensional modelling:
  - grain;
  - facts and measures (additive, semi-additive and non-additive);
  - star and snowflake schemas.
- Fact tables: transaction, periodic snapshot, accumulating snapshot.
- Dimensions:
  - surrogate keys;
  - SCD Types 0–3;
  - conformed, role-playing, degenerate and junk dimensions.
- Performance and trade-offs.

## The model
| Table | Grain / role | Keys |
|---|---|---|
| `dw.dim_date` | one row per day, 2025–2027 | `date_key` = yyyyMMdd |
| `dw.dim_member` | one row per member version (Type 2: plan, region) | `member_sk` (IDENTITY), `member_id`, `effective_from/to`, `is_current` |
| `dw.dim_provider` | one row per provider version (Type 1 name, Type 2 network) | `provider_sk` |
| `dw.dim_diagnosis`, `dw.dim_procedure` | reference codes | `diagnosis_sk`, `procedure_sk` |
| `dw.fact_claim_line` | transaction: one claim line | all dimension keys, looked up as of the service date |
| `dw.fact_claim_lifecycle` | accumulating snapshot: one claim | service / submitted / adjudicated / paid date keys |
| `dw.fact_member_month` | periodic snapshot: one member per month enrolled | `month_key`, `member_sk` |
| `mart_finance.pmpm_by_plan`, `mart_finance.payment_speed`, `mart_quality.utilisation` | marts | |

## Real results from the course machine
The course machine has 2 cores and was shared with video rendering, so timings vary.

| Measurement | Result |
|---|---|
| Flat extract | 2,037 rows, 671 members, each member fact stored 3.0 times; M04350 has "Coast" and "coast" |
| 3NF and back | the same 2,037 rows and 817,962.61 paid |
| `ADD CONSTRAINT … PRIMARY KEY` | not supported on these Delta tables; keys checked in the pipeline (0 orphans) |
| SCD Type 2, members | 2,328 change rows → 1,739 real changes; 9,739 versions, 8,000 current, 0 overlaps |
| SCD providers | 8 names overwritten (Type 1); 16 network rows → 6 real changes (Type 2) |
| Fact reconciliation | 901,115 lines; 0 missing keys; 349,501,728.21 paid in source, fact and member-month snapshot |
| Member months | 176,000, of which 31,839 had no claims |
| 2025 paid by plan, then vs now | GOLD 33.34 M as it was vs 38.44 M by today's plan (+5.10 M) |
| GOLD June 2026 | star 3,059,502.89 (plan on service date) vs mart 3,042,394.98 (plan on 1st of month) |
| Warm timings | source 2.4 s, star 3.7 s, mart 0.9 s; snowflake 3.4 s vs star 2.6 s |
| ZORDER by date | a one-month query read 2 of 10 files (2.3 MB) instead of 2 of 2 (10.7 MB) |

## Troubleshooting
| You see | Fix |
|---|---|
| A fact row matches two dimension versions | overlapping validity ranges: run the overlap check; fix the SCD load |
| Missing dimension keys in a fact | load dimensions and SCD changes before facts; or map to an "unknown" row on purpose |
| Totals double after a join | a non-unique key on the dimension side (e.g. joining on `member_id` without the date) |
| PMPM looks wrong | it is non-additive: recompute it as Σ paid ÷ Σ member months; exclude incomplete months |
| Floating-point totals (…0000022) | CSV `inferSchema` makes money a double; cast to `DECIMAL` |
| `UNSUPPORTED_FEATURE.TABLE_OPERATION` for PRIMARY KEY | not supported here; check keys in the pipeline |
| `NOT_SUPPORTED_COMMAND_FOR_V2_TABLE` for ANALYZE TABLE | not supported for Delta v2 tables here; Delta's file statistics are used instead |
