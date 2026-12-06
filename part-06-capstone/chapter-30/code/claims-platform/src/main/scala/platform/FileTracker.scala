package platform

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

/** A file that arrived in landing, with what we know about it before reading a single row. */
final case class Arrived(path: String, name: String, size: Long, modifiedMs: Long, source: Source, day: String)

/** What the platform decided about one file. status: LOADED, DUPLICATE (the same bytes were already loaded under another
  * name), REJECTED (failed validation; the run fails so a person looks). */
final case class FileDecision(file: Arrived, sha256: String, status: String, reason: String)

object FileTracker {
  /** Every file in landing that belongs to `day`, for every source, with its SHA-256 and the validation result.
    * Through Spark's binaryFile reader, NOT the Hadoop FileSystem API: on a Unity Catalog cluster only Spark's readers
    * receive the external location's credentials (the first cloud run failed on exactly this). One Spark job per source;
    * hashing and validation run on the executors, next to the bytes. */
  def arrivals(spark: SparkSession, landing: String, day: String, sources: Seq[Source] = Sources.all, expected: Seq[String] = cloud.Schemas.raw.fieldNames.toSeq): Seq[(Arrived, String, Option[String])] =
    sources.flatMap { s =>
      val files = try spark.read.format("binaryFile").load(s"$landing/${s.prefix}") catch { case e: org.apache.spark.sql.AnalysisException if e.getMessage.contains("PATH_NOT_FOUND") => null }
      if (files == null) Nil else {
        val check = udf((name: String, len: Long, bytes: Array[Byte]) => validateBytes(name, s.format, len, bytes, expected).orNull)
        val dayOf = udf((name: String) => s.dayOf(name).orNull)
        files.withColumn("name", element_at(split(col("path"), "/"), -1)).withColumn("day", dayOf(col("name"))).filter(col("day") === day)
          .select(col("path"), col("name"), col("length"), col("modificationTime"), sha2(col("content"), 256).as("sha"), check(col("name"), col("length"), col("content")).as("invalid"))
          .collect().toSeq.map(r => (Arrived(r.getString(0), r.getString(1), r.getLong(2), r.getTimestamp(3).getTime, s, day), r.getString(4), Option(r.getString(5))))
      }
    }.sortBy(_._1.name)

  /** Checks a file's bytes before rows are read: not empty; readable to the end (a cut-off .gz fails here); a CSV header
    * equal to the contract; a first JSON record with the contract's fields. */
  def validateBytes(name: String, format: String, len: Long, bytes: Array[Byte], expected: Seq[String]): Option[String] =
    if (len == 0) Some("empty file")
    else try {
      val raw = new java.io.ByteArrayInputStream(bytes)
      val in = if (name.endsWith(".gz")) new java.util.zip.GZIPInputStream(raw) else raw
      val r = new java.io.BufferedReader(new java.io.InputStreamReader(in, "UTF-8"))
      try {
        val first = r.readLine()
        while (r.readLine() != null) {}                               // reading to the end proves the whole file decompresses
        if (first == null) Some("no lines")
        else if (format == "csv" && first.split(",").map(_.trim).toSeq != expected) Some(s"header is not the contract: $first")
        else if (format == "json" && !expected.forall(c => first.contains("\"" + c + "\""))) Some("first record lacks contract fields")
        else None
      } finally r.close()
    } catch { case e: java.io.IOException => Some(s"unreadable: ${e.getClass.getSimpleName}: ${e.getMessage}") }

  /** The decision for each file. A file whose bytes were already loaded under ANOTHER name is a duplicate; the same name
    * again is a re-run of that file (idempotent), so it is loaded again. */
  def decide(files: Seq[(Arrived, String, Option[String])], loaded: Map[String, String]): Seq[FileDecision] =
    files.foldLeft((loaded, Vector.empty[FileDecision])) { case ((seen, out), (a, sha, invalid)) =>
      val d = invalid match {
        case Some(why) => FileDecision(a, sha, "REJECTED", why)
        case None => seen.get(sha) match {
          case Some(other) if other != a.name => FileDecision(a, sha, "DUPLICATE", s"same bytes as $other, already loaded")
          case _ => FileDecision(a, sha, "LOADED", "")
        }
      }
      (if (d.status == "LOADED") seen + (sha -> a.name) else seen, out :+ d)   // two copies in one batch: the second is the duplicate
    }._2
}
