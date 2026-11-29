package ingest

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** The practical project: one command ingests every configured source with the same framework.
  *   sbt "runMain ingest.IngestAll run"                 recover failed runs, then ingest everything new
  *   sbt "runMain ingest.IngestAll run crash-api"       the same, but the API source crashes after 3 pages (to practise recovery)
  *   sbt "runMain ingest.IngestAll audit"               the audit trail, quarantine and reconciliation */
object IngestAll {
  val api = "http://127.0.0.1:8089"
  def sources(crash: Boolean): Seq[IngestSource] = Seq(
    OrderFiles("data/landing/orders"), EventFiles("data/landing/events"), ProductsApi(api, if (crash) Some(3) else None),
    JdbcTable("customers", "customer_id", "updated_at"), JdbcTable("payments", "payment_id", "updated_at"))

  def main(args: Array[String]): Unit = {
    val spark = Common.session("ingest-all")
    Framework.setup(spark)
    args.toList match {
      case "run" :: rest =>
        val runId = "run-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
        println(s"$runId  (DB user ${Secrets.get("DB_USER")}, password ${Secrets.redact(Secrets.get("DB_PASSWORD"))}, API token ${Secrets.redact(Secrets.get("API_TOKEN"))})")
        Framework.recover(spark)
        sources(rest.contains("crash-api")).foreach(s => Framework.run(spark, s, runId))
      case "audit" :: _ =>
        spark.sql("""SELECT run_id, source, status, rows_read AS read, rows_written AS written, rows_rejected AS rejected,
                    |       watermark_from, watermark_to FROM ops.ingestion_audit ORDER BY started_at, source""".stripMargin).show(40, false)
        println("-- quarantine, by source and reason")
        spark.sql("SELECT source, reason, count(*) AS rows, min(raw) AS example FROM ops.quarantine GROUP BY 1, 2 ORDER BY 1, 2").show(false)
        println("-- reconciliation: the source now vs what bronze holds (latest version of each key)")
        def sourceCount(t: String) = spark.read.format("jdbc").option("url", Secrets.jdbcUrl).option("user", Secrets.get("DB_USER"))
          .option("password", Secrets.get("DB_PASSWORD")).option("query", s"SELECT COUNT(*) AS n FROM $t").load().first().getLong(0)
        import spark.implicits._
        Seq(("customers", "customer_id"), ("payments", "payment_id")).map { case (t, k) =>
          val (s, b) = (sourceCount(t), spark.sql(s"SELECT count(DISTINCT $k) FROM bronze.$t").first().getLong(0)); (t, s, b, b - s)
        }.toDF("table_name", "rows_in_source", "keys_in_bronze", "in_bronze_but_not_in_source").show(false)
      case _ => println("usage: run [crash-api] | audit")
    }
    spark.stop()
  }
}
