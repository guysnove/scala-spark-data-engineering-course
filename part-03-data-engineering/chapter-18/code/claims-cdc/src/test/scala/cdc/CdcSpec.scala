package cdc

import org.apache.spark.sql.SparkSession
import org.scalatest.funsuite.AnyFunSuite

/** Tests for the incremental logic on tiny hand-made events: duplicates, ordering, transactions, late changes. */
class CdcSpec extends AnyFunSuite {
  lazy val spark = SparkSession.builder().master("local[1]").appName("test").config("spark.sql.shuffle.partitions", "1").config("spark.sql.session.timeZone", "UTC").getOrCreate()
  import spark.implicits._
  // (lsn, txn_id, txn_size, commit_ts, op, claim_id, status)
  def ev(rows: (Long, String, Int, String, String, String, String)*) =
    rows.toDF("lsn", "txn_id", "txn_size", "ts", "op", "claim_id", "status").withColumn("commit_ts", org.apache.spark.sql.functions.to_timestamp($"ts"))

  test("a change delivered twice counts once") {
    val e = ev((1, "t1", 1, "2026-11-01 08:00:00", "c", "A", "SUBMITTED"), (1, "t1", 1, "2026-11-01 08:00:00", "c", "A", "SUBMITTED"))
    assert(Cdc.dedupe(e).count() == 1)
  }
  test("the latest change wins by lsn, whatever the file order") {
    val e = ev((3, "t3", 1, "2026-11-03 08:00:00", "u", "A", "PAID"), (1, "t1", 1, "2026-11-01 08:00:00", "c", "A", "SUBMITTED"), (2, "t2", 1, "2026-11-02 08:00:00", "u", "A", "ADJUDICATED"))
    assert(Cdc.latestPerClaim(e).select("status").as[String].collect().toSeq == Seq("PAID"))
  }
  test("an incomplete transaction is held back") {
    val e = ev((1, "t1", 2, "2026-11-01 08:00:00", "c", "A", "SUBMITTED"), (3, "t2", 1, "2026-11-01 08:01:00", "c", "C", "SUBMITTED"))
    assert(Cdc.completeTxns(e).as[String].collect().toSeq == Seq("t2"))
  }
  test("a late change is placed in history by lsn, and splits the version around it") {
    val e = ev((1, "t1", 1, "2026-11-01 08:00:00", "c", "A", "SUBMITTED"), (3, "t3", 1, "2026-11-03 08:00:00", "u", "A", "PAID"), (2, "t2", 1, "2026-11-02 08:00:00", "u", "A", "ADJUDICATED"))
    val v = Cdc.versions(e).orderBy("lsn").select($"status", $"valid_to".cast("string"), $"is_current").as[(String, String, Boolean)].collect().toSeq
    assert(v == Seq(("SUBMITTED", "2026-11-02 08:00:00", false), ("ADJUDICATED", "2026-11-03 08:00:00", false), ("PAID", null, true)))
  }
}
