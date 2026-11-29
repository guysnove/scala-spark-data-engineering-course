# Chapter 15 solutions

These programs run inside `../ingestion`, using its data, tables and `local.env`.

1. Do the setup and the `IngestAll` sequence there.
2. `source ../ingestion/local.env`.
3. `sbt "runMain solutions.<Name>"`.

| Name | Exercise |
|---|---|
| ReturnsSource | Guided 4 |
| DetectDeletes | Independent A |
| WatermarkEdge | Independent B (note: adds customer C9999 to the source) |
| ParallelJdbc | Independent C |
