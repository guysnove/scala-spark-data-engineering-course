package ingest

import java.io.ByteArrayInputStream
import java.sql.Timestamp
import java.util.zip.ZipInputStream
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._
import org.apache.spark.sql.types._
import scala.io.Source

/** What one source hands back to the framework for one run. */
case class Extract(data: DataFrame, rejected: DataFrame, rowsRead: Long, files: Seq[String] = Nil,
                   watermarkTo: Option[String] = None, notes: Seq[String] = Nil, sourceCount: Option[Long] = None)

/** A source knows how to read itself; the framework does everything else the same way for every source. */
trait IngestSource {
  def name: String
  def extract(spark: SparkSession, runId: String, watermark: Option[String]): Extract
}

object Framework {
  val auditSchema = "run_id STRING, source STRING, started_at TIMESTAMP, finished_at TIMESTAMP, status STRING, rows_read BIGINT, rows_written BIGINT, rows_rejected BIGINT, watermark_from STRING, watermark_to STRING, files STRING, notes STRING"

  def setup(spark: SparkSession): Unit = {
    Seq("bronze", "ops").foreach(db => spark.sql(s"CREATE DATABASE IF NOT EXISTS $db"))
    spark.sql(s"CREATE TABLE IF NOT EXISTS ops.ingestion_audit ($auditSchema) USING DELTA")
    spark.sql("CREATE TABLE IF NOT EXISTS ops.watermarks (source STRING, value STRING, updated_at TIMESTAMP) USING DELTA")
    spark.sql("CREATE TABLE IF NOT EXISTS ops.files_ingested (source STRING, file STRING, run_id STRING, ingested_at TIMESTAMP) USING DELTA")
    spark.sql("CREATE TABLE IF NOT EXISTS ops.quarantine (source STRING, run_id STRING, reason STRING, raw STRING, source_file STRING) USING DELTA")
  }
  def watermark(spark: SparkSession, source: String): Option[String] =
    spark.sql(s"SELECT value FROM ops.watermarks WHERE source = '$source'").collect().headOption.map(_.getString(0))
  def ingestedFiles(spark: SparkSession, source: String): Set[String] =
    spark.sql(s"SELECT file FROM ops.files_ingested WHERE source = '$source'").collect().map(_.getString(0)).toSet

  /** Recovery: output left behind by FAILED runs is removed before anything else happens. */
  def recover(spark: SparkSession): Unit = {
    val failed = spark.sql("SELECT run_id, source FROM ops.ingestion_audit WHERE status = 'FAILED' AND NOT array_contains(split(coalesce(notes, ''), '; '), 'cleaned')").collect()
    for (r <- failed) {
      val (run, src) = (r.getString(0), r.getString(1))
      if (spark.catalog.tableExists(s"bronze.$src")) spark.sql(s"DELETE FROM bronze.$src WHERE _run_id = '$run'")
      spark.sql(s"DELETE FROM ops.quarantine WHERE run_id = '$run' AND source = '$src'")
      spark.sql(s"UPDATE ops.ingestion_audit SET notes = concat_ws('; ', notes, 'cleaned') WHERE run_id = '$run' AND source = '$src'")
      println(s"recovery: removed partial output of FAILED run $run for $src")
    }
  }

  /** Runs one source: extract -> bronze (with metadata columns) -> quarantine -> file manifest -> watermark -> audit. */
  def run(spark: SparkSession, src: IngestSource, runId: String): Unit = {
    val started = new Timestamp(System.currentTimeMillis())
    val wmFrom = watermark(spark, src.name)
    def audit(status: String, e: Option[Extract], written: Long, note: String) = {
      import spark.implicits._
      Seq((runId, src.name, started, new Timestamp(System.currentTimeMillis()), status, e.map(_.rowsRead).getOrElse(0L), written,
        e.map(_.rejected.count()).getOrElse(0L), wmFrom.orNull, e.flatMap(_.watermarkTo).orNull, e.map(_.files.mkString(",")).getOrElse(""), note))
        .toDF(auditSchema.split(", ").toSeq.map(_.split(" ")(0)): _*).write.format("delta").mode("append").saveAsTable("ops.ingestion_audit")
    }
    try {
      val e = src.extract(spark, runId, wmFrom)
      val out = e.data.withColumn("_source", lit(src.name)).withColumn("_run_id", lit(runId)).withColumn("_ingested_at", current_timestamp())
      // count what we write ourselves: an empty write makes no commit, so "the latest history entry" could be an older one
      val written = if (e.rowsRead == 0) 0L else { val o = out.cache(); o.write.format("delta").mode("append").option("mergeSchema", "true").saveAsTable(s"bronze.${src.name}"); o.count() }
      e.rejected.withColumn("source", lit(src.name)).withColumn("run_id", lit(runId)).select("source", "run_id", "reason", "raw", "source_file")
        .write.format("delta").mode("append").saveAsTable("ops.quarantine")
      if (e.files.nonEmpty) { import spark.implicits._
        e.files.map(f => (src.name, f, runId, started)).toDF("source", "file", "run_id", "ingested_at").write.format("delta").mode("append").saveAsTable("ops.files_ingested") }
      e.watermarkTo.foreach { w => spark.sql(s"DELETE FROM ops.watermarks WHERE source = '${src.name}'")
        spark.sql(s"INSERT INTO ops.watermarks VALUES ('${src.name}', '$w', current_timestamp())") }
      audit("SUCCEEDED", Some(e), written, e.notes.mkString("; "))
      println(f"${src.name}%-10s read ${e.rowsRead}%,7d  written $written%,7d  rejected ${e.rejected.count()}%,4d  watermark ${wmFrom.getOrElse("-")} -> ${e.watermarkTo.getOrElse("-")}" +
        (if (e.notes.nonEmpty) "\n" + e.notes.map("           " + _).mkString("\n") else ""))
    } catch { case t: Throwable =>
      audit("FAILED", None, 0, t.getMessage.linesIterator.next().take(200))
      println(f"${src.name}%-10s FAILED: ${t.getMessage.linesIterator.next().take(120)}")
    }
  }
}

/** CSV order files: plain, .gz, .bz2 (Spark decompresses these itself) and .zip (unpacked here). New files only.
  * Handles schema drift (known renames, new columns) and quarantines lines that can't be parsed. */
case class OrderFiles(dir: String) extends IngestSource {
  val name = "orders"
  val expected = Seq("order_id", "order_ts", "customer_id", "product_id", "qty", "unit_price")
  val renames = Map("quantity" -> "qty")                          // agreed with the source team
  def extract(spark: SparkSession, runId: String, wm: Option[String]): Extract = {
    import spark.implicits._
    val seen = Framework.ingestedFiles(spark, name)
    val files = new java.io.File(dir).listFiles().map(_.getPath).filterNot(p => p.endsWith("_state") || seen(p)).sorted.toSeq
    val notes = scala.collection.mutable.Buffer[String]()
    val parts = files.map { f =>
      val lines: Seq[String] =
        if (f.endsWith(".zip")) {                                   // Spark can't read zip: unpack each entry's lines
          val zin = new ZipInputStream(new ByteArrayInputStream(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(f))))
          Iterator.continually(zin.getNextEntry).takeWhile(_ != null).flatMap { _ => val ls = Source.fromInputStream(zin, "UTF-8").getLines().toList; ls.headOption.toSeq ++ ls.drop(1) }.toList
            .zipWithIndex.filter { case (l, i) => i == 0 || !l.startsWith("order_id,") }.map(_._1)   // keep one header
        } else spark.read.text(f).as[String].collect().toSeq        // .gz / .bz2 decompressed by Spark's codecs
      val header = lines.head.split(",").map(_.trim).toSeq
      val mapped = header.map(h => renames.getOrElse(h, h))
      val added = mapped.filterNot(expected.contains); val renamed = header.filter(renames.contains)
      if (renamed.nonEmpty) notes += s"schema drift in ${new java.io.File(f).getName}: renamed ${renamed.map(h => s"$h->${renames(h)}").mkString(", ")}"
      if (added.nonEmpty) notes += s"schema drift in ${new java.io.File(f).getName}: new column(s) ${added.mkString(", ")} (added to bronze)"
      val schema = StructType(mapped.map(StructField(_, StringType)) :+ StructField("_corrupt", StringType))
      spark.read.schema(schema).option("header", "false").option("mode", "PERMISSIVE").option("columnNameOfCorruptRecord", "_corrupt")
        .csv(lines.drop(1).toDS()).withColumn("_source_file", lit(f)).cache()
    }
    val all = parts.reduceOption(_.unionByName(_, allowMissingColumns = true)).getOrElse(spark.emptyDataFrame)
    if (files.isEmpty) return Extract(spark.emptyDataFrame, Seq.empty[(String, String, String)].toDF("reason", "raw", "source_file"), 0, Nil, None, Seq("no new files"))
    val dataCols = all.columns.filterNot(_.startsWith("_"))
    val withRaw = all.withColumn("_raw", coalesce(col("_corrupt"), concat_ws(",", dataCols.toSeq.map(col): _*)))   // the line as received
    val typed = withRaw.select(dataCols.map {
      case "order_ts" => expr("try_to_timestamp(order_ts)").as("order_ts")      // invalid -> null, checked below
      case "qty" => expr("try_cast(qty AS INT)").as("qty")
      case "unit_price" => expr("try_cast(unit_price AS DECIMAL(10,2))").as("unit_price")
      case other => col(other)
    }.toSeq ++ Seq(col("_source_file"), col("_corrupt"), col("_raw")): _*)
    val bad = col("_corrupt").isNotNull || col("order_id").isNull || col("order_ts").isNull || col("qty").isNull || col("unit_price").isNull
    val rejected = typed.filter(bad).select(when(col("_corrupt").isNotNull, "unparseable line").otherwise("invalid value (timestamp, qty or price)").as("reason"),
      col("_raw").as("raw"), col("_source_file").as("source_file"))
    Extract(typed.filter(!bad).drop("_corrupt", "_raw"), rejected, all.count(), files, None, notes.toSeq)
  }
}

/** JSON events: explicit schema (nested), new files only. */
case class EventFiles(dir: String) extends IngestSource {
  val name = "events"
  val schema = "event_id STRING, ts TIMESTAMP, type STRING, customer STRUCT<id: STRING, device: STRING>, items ARRAY<STRING>, _corrupt STRING"
  def extract(spark: SparkSession, runId: String, wm: Option[String]): Extract = {
    import spark.implicits._
    val seen = Framework.ingestedFiles(spark, name)
    val files = new java.io.File(dir).listFiles().map(_.getPath).filterNot(seen).sorted.toSeq
    if (files.isEmpty) return Extract(spark.emptyDataFrame, Seq.empty[(String, String, String)].toDF("reason", "raw", "source_file"), 0, Nil, None, Seq("no new files"))
    val df = spark.read.schema(schema).option("columnNameOfCorruptRecord", "_corrupt").json(files: _*).withColumn("_source_file", col("_metadata.file_path")).cache()
    Extract(df.filter(col("_corrupt").isNull).drop("_corrupt"), df.filter(col("_corrupt").isNotNull).select(lit("unparseable JSON").as("reason"), col("_corrupt").as("raw"), col("_source_file").as("source_file")),
      df.count(), files)
  }
}

/** A REST API, landed page by page (raw), then parsed. Incremental with updated_since = the last watermark. */
case class ProductsApi(baseUrl: String, crashAfterPages: Option[Int] = None) extends IngestSource {
  val name = "products"
  def extract(spark: SparkSession, runId: String, wm: Option[String]): Extract = {
    import spark.implicits._
    val client = new ApiClient(baseUrl, Secrets.get("API_TOKEN"))
    val dir = s"data/landing/api/products/${wm.map(_.replaceAll("[^0-9]", "")).getOrElse("full")}"   // one folder per window: resumable
    val (fetched, pages, total) = client.landAll("/api/v1/products", dir, 100, wm.fold("")(w => s"&updated_since=$w"), crashAfterPages)
    val pageSchema = "page INT, total_pages INT, total INT, data ARRAY<STRUCT<product_id: STRING, name: STRING, category: STRING, price: DECIMAL(10,2), updated_at: STRING>>"
    val raw = spark.read.schema(pageSchema).json(s"$dir/page_*.json")      // explicit schema: works even when a page is empty
    val rows = raw.select(explode(col("data")).as("p")).select("p.*").withColumn("updated_at", to_timestamp(col("updated_at")))
    val n = rows.count()
    val wmTo = rows.agg(max("updated_at")).first().get(0) match { case null => wm; case t => Some(t.toString.replace(' ', 'T').take(19) + "Z") }
    val check = if (n == total) s"reconciled: API reported $total, received $n" else s"MISMATCH: API reported $total, received $n"
    if (n != total) sys.error(check)
    Extract(rows, Seq.empty[(String, String, String)].toDF("reason", "raw", "source_file"), n, Nil, wmTo, Seq(s"$fetched page(s) fetched this run, $pages in total; $check"), Some(total))
  }
}

/** A database table over JDBC: full the first time, then incremental by a high-watermark column. */
case class JdbcTable(table: String, key: String, watermarkCol: String, partitions: Int = 1) extends IngestSource {
  val name = table
  def extract(spark: SparkSession, runId: String, wm: Option[String]): Extract = {
    import spark.implicits._
    val where = wm.fold("")(w => s" WHERE $watermarkCol > TIMESTAMP '$w'")
    val df = spark.read.format("jdbc").option("url", Secrets.jdbcUrl).option("user", Secrets.get("DB_USER")).option("password", Secrets.get("DB_PASSWORD"))
      .option("query", s"SELECT * FROM $table$where").load().cache()
    val n = df.count()
    val wmTo = if (n == 0) wm else Some(df.agg(max(col(watermarkCol))).first().getTimestamp(0).toString.take(19))
    val sourceCount = spark.read.format("jdbc").option("url", Secrets.jdbcUrl).option("user", Secrets.get("DB_USER")).option("password", Secrets.get("DB_PASSWORD"))
      .option("query", s"SELECT COUNT(*) AS n FROM $table").load().first().getLong(0)
    Extract(df.toDF(df.columns.toSeq.map(_.toLowerCase): _*), Seq.empty[(String, String, String)].toDF("reason", "raw", "source_file"), n, Nil, wmTo,
      Seq(s"${if (wm.isEmpty) "full" else "incremental"} extract ($watermarkCol > ${wm.getOrElse("-")}); rows in source now: $sourceCount"), Some(sourceCount))
  }
}
