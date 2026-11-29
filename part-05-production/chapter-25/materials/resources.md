# Chapter 25 — References

## Testing Scala and Spark
- ScalaTest user guide (AnyFunSuite, tags, runner arguments -l / -n / -u / -oD): https://www.scalatest.org/user_guide
- sbt testing (testOnly, fork, parallelExecution, test arguments): https://www.scala-sbt.org/1.x/docs/Testing.html
- ScalaCheck (property-based testing; generators and shrinking): https://scalacheck.org/
- Spark SQL functions used for parsing without failures (try_cast, try_to_date, try_to_timestamp): https://spark.apache.org/docs/latest/api/sql/index.html
- Structured Streaming programming guide (memory sink, watermarks, dropDuplicatesWithinWatermark): https://spark.apache.org/docs/latest/streaming/index.html

## Delta Lake
- MERGE (upserts, idempotent loads): https://docs.delta.io/latest/delta-update.html

## Project documents
- `code/claims-pipeline/docs/code-review-checklist.md`
- `code/claims-pipeline/docs/tech-debt.md`
- `code/claims-pipeline/src/test/resources/contracts/claims_v1.json`

## Case study
- Public Health England, "PHE statement on delayed reporting of COVID-19 cases" (5 October 2020): https://www.gov.uk/government/news/phe-statement-on-delayed-reporting-of-covid-19-cases
- The Register, report of 5 October 2020 on the missing cases, citing the BBC's account of the .xls row limit: https://www.theregister.com/2020/10/05/excel_england_coronavirus_contact_error/
