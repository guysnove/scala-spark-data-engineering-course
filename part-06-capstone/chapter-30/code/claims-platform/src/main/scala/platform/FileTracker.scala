package platform

import java.security.MessageDigest
import org.apache.hadoop.fs.{FileSystem, Path}
import org.apache.spark.sql.SparkSession

/** A file that arrived in landing, with what we know about it before reading a single row. */
final case class Arrived(path: String, name: String, size: Long, modifiedMs: Long, source: Source, day: String)

/** What the platform decided about one file. status: LOADED, DUPLICATE (the same bytes were already loaded under another
  * name), REJECTED (failed validation; the run fails so a person looks). */
final case class FileDecision(file: Arrived, sha256: String, status: String, reason: String)

object FileTracker {
  /** Every file in landing that belongs to `day`, for every source. */
  def arrivals(spark: SparkSession, landing: String, day: String, sources: Seq[Source] = Sources.all): Seq[Arrived] =
    sources.flatMap { s =>
      val dir = new Path(s"$landing/${s.prefix}")
      val fs = dir.getFileSystem(spark.sparkContext.hadoopConfiguration)
      if (!fs.exists(dir)) Nil
      else fs.listStatus(dir).toSeq.filter(_.isFile).flatMap { st =>
        val n = st.getPath.getName
        s.dayOf(n).filter(_ == day).map(d => Arrived(st.getPath.toString, n, st.getLen, st.getModificationTime, s, d))
      }
    }.sortBy(_.name)

  /** SHA-256 of the file's bytes: the file's fingerprint, whatever its name. */
  def sha256(spark: SparkSession, path: String): String = {
    val p = new Path(path); val in = p.getFileSystem(spark.sparkContext.hadoopConfiguration).open(p)
    try {
      val md = MessageDigest.getInstance("SHA-256"); val buf = new Array[Byte](1 << 20); var n = in.read(buf)
      while (n > 0) { md.update(buf, 0, n); n = in.read(buf) }
      md.digest().map("%02x".format(_)).mkString
    } finally in.close()
  }

  /** Checks a file before it is read: not empty; readable (a truncated .gz fails here); CSV header = the contract. */
  def validate(spark: SparkSession, a: Arrived, expected: Seq[String]): Option[String] =
    if (a.size == 0) Some("empty file")
    else try {
      val p = new Path(a.path); val conf = spark.sparkContext.hadoopConfiguration
      val raw = p.getFileSystem(conf).open(p)
      val in = if (a.name.endsWith(".gz")) new java.util.zip.GZIPInputStream(raw) else raw
      val r = new java.io.BufferedReader(new java.io.InputStreamReader(in, "UTF-8"))
      try {
        val first = r.readLine()
        var lines = 0L; while (r.readLine() != null) lines += 1          // reading to the end proves the whole file decompresses
        if (first == null) Some("no lines")
        else if (a.source.format == "csv" && first.split(",").map(_.trim).toSeq != expected) Some(s"header is not the contract: $first")
        else if (a.source.format == "json" && !expected.forall(c => first.contains("\"" + c + "\""))) Some("first record lacks contract fields")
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
