# Chapter 13 — References

## Spark SQL
- SQL reference (SELECT, joins, GROUP BY, ROLLUP, PIVOT, CTEs, window functions): https://spark.apache.org/docs/latest/sql-ref.html
- SELECT syntax, including QUALIFY and the WINDOW clause: https://spark.apache.org/docs/latest/sql-ref-syntax-qry-select.html
- SQL pipe syntax (Spark 4): https://spark.apache.org/docs/latest/sql-pipe-syntax.html
- Parameterized queries (`spark.sql(sqlText, args)`): https://spark.apache.org/docs/latest/api/scala/org/apache/spark/sql/SparkSession.html
- EXPLAIN: https://spark.apache.org/docs/latest/sql-ref-syntax-qry-explain.html
- Built-in functions (`transform`, `filter`, `aggregate`, `count_if`, ...): https://spark.apache.org/docs/latest/api/sql/index.html

## Delta Lake (OSS)
- Documentation home: https://docs.delta.io/
- Quickstart and Spark configuration (extension and catalog): https://docs.delta.io/quick-start/
- Table batch reads and writes (replaceWhere, mergeSchema, overwriteSchema): https://docs.delta.io/delta-batch/
- Update, delete, merge: https://docs.delta.io/delta-update/
- Constraints: https://docs.delta.io/delta-constraints/
- Table utility commands (HISTORY, DETAIL, RESTORE, VACUUM): https://docs.delta.io/delta-utility/
- Optimizations (OPTIMIZE, Z-ordering) and liquid clustering: https://docs.delta.io/optimizations-oss/ · https://docs.delta.io/delta-clustering/ (Delta 3.1+)
- Deletion vectors: https://docs.delta.io/delta-deletion-vectors/
- Concurrency control: https://docs.delta.io/concurrency-control/
- Transaction log protocol: https://github.com/delta-io/delta/blob/master/PROTOCOL.md
- UniForm (Iceberg/Hudi readers): https://docs.delta.io/delta-uniform/

## Other open table formats
- Apache Iceberg: https://iceberg.apache.org/docs/latest/
- Apache Hudi: https://hudi.apache.org/docs/overview
- Apache XTable (incubating): https://xtable.apache.org/

## Case study
- M. Armbrust et al., "Delta Lake: High-Performance ACID Table Storage over Cloud Object Stores", *PVLDB* 13(12), 2020: https://vldb.org/pvldb/vol13/p3411-armbrust.pdf
