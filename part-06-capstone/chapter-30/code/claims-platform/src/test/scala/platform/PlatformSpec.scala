package platform

import cloud.{Args, Day, Schemas, SparkTestSuite}
import java.nio.file.{Files, Paths}
import org.apache.spark.sql.functions._

class FileTrackerSpec extends SparkTestSuite {
  private val header = Schemas.raw.fieldNames.mkString(",")
  private val claims = Sources.byName("claims_csv"); private val portal = Sources.byName("portal_json")
  private def file(dir: String, name: String, body: Array[Byte]) = { val p = Paths.get(dir, name); Files.write(p, body); p.toString }
  private def gz(s: String) = { val b = new java.io.ByteArrayOutputStream(); val z = new java.util.zip.GZIPOutputStream(b); z.write(s.getBytes("UTF-8")); z.close(); b.toByteArray }
  private def arrived(path: String, s: Source) = { val n = Paths.get(path).getFileName.toString; Arrived("file:" + path, n, Files.size(Paths.get(path)), 0, s, s.dayOf(n).get) }

  test("a file name says which source and which day it belongs to") {
    assert(claims.dayOf("claims_2026-11-06.csv.gz").contains("2026-11-06")); assert(claims.dayOf("claims_2026-11-06_resend.csv").contains("2026-11-06"))
    assert(portal.dayOf("portal_2026-11-06.jsonl").contains("2026-11-06")); assert(claims.dayOf("notes.txt").isEmpty)
  }
  test("validation: a good gzip file passes; empty, wrong header and cut-off gzip are rejected, with the reason") {
    val ok = gz(s"$header\nC1,1,M00001,2026-10-01,10.00,PAID,2026-11-06 10:00:00\n"); val exp = Schemas.raw.fieldNames.toSeq
    val v = (n: String, b: Array[Byte]) => FileTracker.validateBytes(n, "csv", b.length, b, exp)
    assert(v("claims_2026-11-06.csv.gz", ok).isEmpty)
    assert(v("claims_2026-11-07.csv", Array[Byte]()).contains("empty file"))
    assert(v("claims_2026-11-08.csv", "id,amount\n1,2\n".getBytes).exists(_.startsWith("header is not the contract")))
    assert(v("claims_2026-11-09.csv.gz", ok.take(ok.length / 2)).exists(_.startsWith("unreadable: EOFException")))
  }
  test("arrivals: files of the day, through Spark's binaryFile reader, with SHA-256 and the validation result") {
    val d = tempDir("landing"); java.nio.file.Files.createDirectories(Paths.get(d, "claims"))
    file(s"$d/claims", "claims_2026-11-06.csv", s"$header\nC1,1,M00001,2026-10-01,10.00,PAID,2026-11-06 10:00:00\n".getBytes)
    file(s"$d/claims", "claims_2026-11-07.csv", "abc".getBytes); file(s"$d/claims", "readme.txt", "x".getBytes)
    val got = FileTracker.arrivals(spark, "file:" + d, "2026-11-06")
    assert(got.map(_._1.name) == Seq("claims_2026-11-06.csv")); assert(got.head._3.isEmpty); assert(got.head._2.length == 64)
    assert(FileTracker.arrivals(spark, "file:" + d, "2026-11-07").head._3.exists(_.startsWith("header is not the contract")))
  }
  test("the same bytes under another name are a duplicate; the same file again is a re-run; a rejected file stays rejected") {
    val a = Arrived("p/a", "claims_2026-11-06.csv.gz", 1, 0, claims, "2026-11-06"); val b = a.copy(name = "claims_2026-11-06_resend.csv.gz")
    val ds = FileTracker.decide(Seq((a, "h1", None), (b, "h1", None)), Map.empty)
    assert(ds.map(_.status) == Seq("LOADED", "DUPLICATE")); assert(ds(1).reason == "same bytes as claims_2026-11-06.csv.gz, already loaded")
    assert(FileTracker.decide(Seq((a, "h1", None)), Map("h1" -> a.name)).map(_.status) == Seq("LOADED"))
    assert(FileTracker.decide(Seq((a, "h2", Some("empty file"))), Map.empty).map(_.status) == Seq("REJECTED"))
  }
  test("both readers produce the same raw shape: JSON lines and gzipped CSV land in one bronze schema") {
    val d = tempDir("landing")
    val c = arrived(file(d, "claims_2026-11-06.csv.gz", gz(s"$header\nC1,1,M00001,2026-10-01,10.00,PAID,2026-11-06 10:00:00\n")), claims)
    val j = arrived(file(d, "portal_2026-11-06.jsonl", """{"claim_id":"C2","version":"1","member_id":"M00002","service_date":"2026-10-02","amount":"20.00","status":"PAID","updated_at":"2026-11-06 11:00:00"}""".getBytes), portal)
    val df = Ingest.read(spark, FileDecision(c, "h1", "LOADED", "")).unionByName(Ingest.read(spark, FileDecision(j, "h2", "LOADED", "")))
    assert(df.columns.toSeq == Schemas.raw.fieldNames.toSeq ++ Seq("source_file", "source_system", "file_sha256"))
    assert(df.select("claim_id", "source_system").collect().map(r => r.getString(0) -> r.getString(1)).toSet == Set("C1" -> "clearinghouse", "C2" -> "provider-portal"))
  }
  test("the fingerprint is the SHA-256 of the bytes") {
    val d = tempDir("landing"); java.nio.file.Files.createDirectories(Paths.get(d, "claims")); file(s"$d/claims", "claims_2026-11-06.csv", "abc".getBytes)
    assert(FileTracker.arrivals(spark, "file:" + d, "2026-11-06").head._2 == "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad")   // FIPS 180-2 test vector
  }
  test("the day must be a real date: missing, empty and impossible days fail before Spark starts") {
    assert(Day(Args.parse(Array("--day=2026-11-06"))) == "2026-11-06")
    for (bad <- Seq(Array("--day="), Array("--day=2026-13-01"), Array[String]())) intercept[IllegalArgumentException](Day(Args.parse(bad)))
  }
}

class EnrollmentGoldSpec extends SparkTestSuite {
  import spark.implicits._
  private def d(s: String) = java.sql.Date.valueOf(s)
  test("SCD2 changes: a new member and a changed plan are found; an unchanged member is not") {
    val current = Seq(("M1", "COMMERCIAL"), ("M2", "MEDICAID")).toDF("member_id", "plan")
    val snap = Seq(("M1", "COMMERCIAL", d("2026-01-01")), ("M2", "COMMERCIAL", d("2026-11-07")), ("M3", "MEDICAID", d("2026-11-07"))).toDF("member_id", "plan", "effective_from")
    assert(Enrollment.changes(current, snap).as[(String, String, java.sql.Date, String)].collect().toSet ==
      Set(("M2", "COMMERCIAL", d("2026-11-07"), "CHANGED"), ("M3", "MEDICAID", d("2026-11-07"), "NEW")))
  }
  test("point in time: each claim is priced by the plan valid on its service date, and the dimension is broadcast") {
    val plans = Seq(("M2", "MEDICAID", d("2026-01-01"), d("2026-11-06"), false), ("M2", "COMMERCIAL", d("2026-11-07"), d("9999-12-31"), true))
      .toDF("member_id", "plan", "valid_from", "valid_to", "is_current")
    val claims = Seq(("M2", d("2026-11-01"), BigDecimal(100), "PAID"), ("M2", d("2026-11-08"), BigDecimal(50), "PAID"), ("M9", d("2026-11-02"), BigDecimal(7), "PAID"))
      .toDF("member_id", "service_date", "amount", "status")
    val out = Gold.paidByPlanMonth(claims, plans)
    assert(out.select("plan", "paid").as[(String, java.math.BigDecimal)].collect().map { case (p, x) => p -> x.intValue }.toSet ==
      Set("MEDICAID" -> 100, "COMMERCIAL" -> 50, "NO PLAN ON FILE" -> 7))
    assert(out.queryExecution.executedPlan.toString.contains("BroadcastHashJoin"))
  }
  test("ops_daily: a claim cared for more than 60 days before it arrived is late-arriving") {
    val bronze = Seq(("2026-11-06", "2026-08-15"), ("2026-11-06", "2026-10-30")).toDF("load_day", "service_date").withColumn("load_day", $"load_day".cast("date"))
    val q = Seq(d("2026-11-06")).toDF("load_day")
    val log = Seq(("a.csv", "2026-11-06", "LOADED", java.sql.Timestamp.valueOf("2026-12-06 10:00:00")), ("b.csv", "2026-11-06", "DUPLICATE", java.sql.Timestamp.valueOf("2026-12-06 10:00:00")))
      .toDF("file_name", "day", "status", "logged_at")
    val r = Gold.opsDaily(bronze, q, log).first()
    assert(r.getAs[Long]("late_arriving") == 1 && r.getAs[Long]("files_loaded") == 1 && r.getAs[Long]("duplicates") == 1 && r.getAs[Long]("quarantined") == 1)
  }
}
