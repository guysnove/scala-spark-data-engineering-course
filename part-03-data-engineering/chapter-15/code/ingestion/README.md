# ingestion (Chapter 15)

## Setup
```
bash scripts/make-local-secrets.sh && source local.env    # random local credentials; local.env is git-ignored
sbt "runMain ingest.MakeSources"                           # files in data/landing, H2 database in data/db
sbt "runMain ingest.MockApi"                               # the local REST API (keep it running, in another terminal)
```

## Programs
| Name | Topic |
|---|---|
| Framework.scala | `IngestSource` trait; `Framework.run` (bronze + metadata, quarantine, manifest, watermark, audit); `recover`; sources `OrderFiles`, `EventFiles`, `ProductsApi`, `JdbcTable` |
| ApiClient.scala / ApiDemo | retries (429 Retry-After, 5xx backoff, no retry on 4xx); resumable pagination |
| Compressed | gz / bz2 / zip and splittability |
| FileArrival [reset] | Structured Streaming file source, checkpoint, AvailableNow |
| ChangeDataFeed | watermark vs Delta Change Data Feed, applied with MERGE |
| IngestAll `run` [`crash-api`] · `audit` | **the practical project** |
| SourceChanges | changes the database (and the API's catalogue) after the first load |
| BronzeTour | lineage, versions, monitoring and schema from bronze and ops tables |
