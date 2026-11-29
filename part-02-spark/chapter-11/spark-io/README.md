# spark-io (Chapter 11)

Run `sbt "runMain io.MakeSources"` first. It creates:
- `sources/`: 3 order CSVs, customers.json, app.log, and an H2 database with a `products` table;
- `data/sales`: 3 M rows of Parquet.

Then run each program with `sbt "runMain io.<Name>"`:

| Name | Topic |
|---|---|
| ReadCsv | inferred vs explicit schema, nullValue, PERMISSIVE / DROPMALFORMED / FAILFAST |
| ReadJson, ReadText | nested JSON (struct, array, explode); parsing log lines |
| NullValues | null semantics, na.fill / na.drop, nullValue on write |
| Jdbc | reading/writing H2 over JDBC; partitioned reads; pushdown |
| Formats, ParquetInside, Compression | CSV/JSON/Parquet/ORC/Avro measured; Parquet footer; codecs and splittability |
| SchemaEvolution | mergeSchema; an incompatible change |
| SaveModes, WriteAnatomy | save modes; part files, _SUCCESS, the Avro schema |
| Partitioned, SmallFiles | partitionBy + pruning (scan metrics); small files and compaction |
| Ingest [date] | **the practical project**: four sources → lake/ + quarantine/, idempotent per date |
