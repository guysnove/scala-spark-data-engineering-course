package pipe

import org.apache.spark.sql.execution.streaming.runtime.MemoryStream
import org.apache.spark.sql.functions._

/** Integration and incremental tests: the real pipeline, real Delta tables in a temporary folder, fixture files. */
class PipelineSpec extends SparkTestSuite {
  val fixtures = getClass.getResource("/fixtures").getPath

  test("day 1: every row is accounted for, valid or quarantined", Slow) {
    val lake = tempDir("day1")
    val r = Pipeline.run(spark, fixtures, lake, "2026-11-01", "2026-11-02")
    assert(r.read == 13 && r.valid + r.quarantined == r.read)
    assert(r.quarantined == 6, "C004 negative, C005 bad date, C006 no member, C007 n/a amount, C008 status, C009 future")
    assert(r.silverRows == 5, "C001 (v2), C002, C003, C010, C011 (duplicate collapsed)")
    val q = spark.read.format("delta").load(s"$lake/quarantine").select(explode(col("issues"))).as[String](org.apache.spark.sql.Encoders.STRING).collect().toSet
    assert(q == Set("bad amount", "bad service_date", "missing member", "unknown status", "future service_date"))
  }

  test("day 2 updates and inserts; an older version never overwrites a newer one", Slow) {
    val lake = tempDir("day2")
    Pipeline.run(spark, fixtures, lake, "2026-11-01", "2026-11-02")
    val r = Pipeline.run(spark, fixtures, lake, "2026-11-02", "2026-11-02")
    val s = spark.read.format("delta").load(s"$lake/silver")
    def status(id: String) = s.filter(col("claim_id") === id).select("status").first().getString(0)
    assert(r.silverRows == 7)
    assert(status("C002") == "PAID" && status("C003") == "DENIED", "updated to version 2")
    assert(status("C001") == "PAID", "a late copy of version 1 did not undo version 2")
    assert(status("C013") == "APPROVED", "same version: the later update wins")
  }

  test("re-running a day changes nothing (idempotent)", Slow) {
    val lake = tempDir("rerun")
    Pipeline.run(spark, fixtures, lake, "2026-11-01", "2026-11-02"); Pipeline.run(spark, fixtures, lake, "2026-11-02", "2026-11-02")
    val before = spark.read.format("delta").load(s"$lake/silver").collect().map(_.toString).sorted.toSeq
    val goldBefore = spark.read.format("delta").load(s"$lake/gold").collect().map(_.toString).sorted.toSeq
    Pipeline.run(spark, fixtures, lake, "2026-11-02", "2026-11-02")
    assert(spark.read.format("delta").load(s"$lake/silver").collect().map(_.toString).sorted.toSeq == before)
    assert(spark.read.format("delta").load(s"$lake/gold").collect().map(_.toString).sorted.toSeq == goldBefore)
  }

  test("a day with no files fails loudly, before writing anything", Slow) {
    val lake = tempDir("nofiles")
    val e = intercept[IllegalArgumentException](Pipeline.run(spark, fixtures, lake, "2026-11-09", "2026-11-09"))
    assert(e.getMessage.contains("no input files") && !new java.io.File(s"$lake/bronze").exists())
  }
}

/** Streaming test: the streaming variant of the rules, fed by a MemoryStream, micro-batch by micro-batch. */
class StreamingSpec extends SparkTestSuite {
  test("streaming silver drops invalid rows and duplicates across micro-batches") {
    import spark.implicits._
    implicit val ctx = spark.sqlContext
    val in = MemoryStream[(String, String, String, String, String, String, String, String)]
    val parsed = Transform.parse(in.toDF().toDF((Schemas.raw.fieldNames :+ "source_file").toIndexedSeq: _*))
    val q = Transform.streamingSilver(parsed, "2026-11-02").select("claim_id", "version")
      .writeStream.format("memory").queryName("silver_stream").outputMode("append").start()
    def row(id: String, v: String, amount: String, at: String) = (id, v, "M1", "2026-10-03", amount, "PAID", s"2026-11-01 $at", "s.csv")
    in.addData(row("C1", "1", "10", "08:00:00"), row("C2", "1", "-1", "08:01:00")); q.processAllAvailable()
    in.addData(row("C1", "1", "10", "08:05:00"), row("C3", "1", "5", "08:06:00")); q.processAllAvailable()   // C1 v1 again: a duplicate
    val out = spark.table("silver_stream").as[(String, Int)].collect().toSeq.sorted
    q.stop()
    assert(out == Seq(("C1", 1), ("C3", 1)))
  }
}

/** Regression tests: the full pipeline's gold output for the fixtures, compared with an approved ("golden") file.
  * Any change to the numbers fails the build until someone reviews it and approves a new golden file. */
class RegressionSpec extends SparkTestSuite {
  test("gold after day 1 and day 2 matches the approved output", Slow) {
    val lake = tempDir("golden")
    val fixtures = getClass.getResource("/fixtures").getPath
    Pipeline.run(spark, fixtures, lake, "2026-11-01", "2026-11-02"); Pipeline.run(spark, fixtures, lake, "2026-11-02", "2026-11-02")
    val actual = spark.read.format("delta").load(s"$lake/gold").orderBy("member_id", "month")
      .collect().map(r => Seq(r.get(0), r.get(1), r.get(2), Option(r.get(3)).map(_.toString).getOrElse("")).mkString(",")).toSeq
    val golden = scala.io.Source.fromResource("golden/gold_after_day2.csv").getLines().drop(1).toSeq
    assert(actual == golden, s"\n  actual: ${actual.mkString(" | ")}\n  golden: ${golden.mkString(" | ")}")
  }
}
