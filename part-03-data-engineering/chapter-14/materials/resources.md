# Chapter 14 — References

## Data modelling
- Kimball Group, "Dimensional Modeling Techniques" (four-step design, grain, fact table types, SCD types): https://www.kimballgroup.com/data-warehouse-business-intelligence-resources/kimball-techniques/dimensional-modeling-techniques/
- R. Kimball, M. Ross, *The Data Warehouse Toolkit*, 3rd ed., Wiley, 2013.
- E. F. Codd, "A Relational Model of Data for Large Shared Data Banks", *Communications of the ACM* 13(6), 1970: https://doi.org/10.1145/362384.362685

## Spark SQL and Delta Lake
- GROUP BY (GROUPING SETS, ROLLUP, CUBE): https://spark.apache.org/docs/latest/sql-ref-syntax-qry-select-groupby.html
- Set operators (UNION, INTERSECT, EXCEPT): https://spark.apache.org/docs/latest/sql-ref-syntax-qry-select-setops.html
- Built-in functions (`percentile_approx`, `xxhash64`, `max_by`): https://spark.apache.org/docs/latest/api/sql/index.html
- Delta Lake: identity columns, MERGE, OPTIMIZE / Z-order: https://docs.delta.io/delta-batch/ · https://docs.delta.io/delta-update/ · https://docs.delta.io/optimizations-oss/
- Delta Lake MERGE examples, including the SCD Type 2 pattern: https://docs.delta.io/delta-update/

## Case study
- NASA, *Mars Climate Orbiter Mishap Investigation Board Phase I Report*, 10 November 1999: https://llis.nasa.gov/llis_lib/pdf/1009464main1_0641-mr.pdf
- NASA press release, 10 November 1999: https://nssdc.gsfc.nasa.gov/planetary/text/mco_pr_19991110.txt
