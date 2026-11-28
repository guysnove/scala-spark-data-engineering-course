package txn.app

import java.time.YearMonth
import org.scalatest.funsuite.AnyFunSuite
import org.scalatest.matchers.should.Matchers
import scala.collection.mutable
import scala.util.{Failure, Success, Try}
import txn.core.{RuleSettings, Segment}

/** Test doubles: a fake source (lines in memory) and a fake sink (records what would have been written). No files
  * touched.
  */
class FakeSource(files: Map[String, List[String]]) extends LineSource {
  def lines(path: String): Try[List[String]] =
    files.get(path).map(Success(_)).getOrElse(Failure(new java.io.FileNotFoundException(path)))
}
class RecordingSink extends ReportSink {
  val written                                               = mutable.Map[String, List[String]]()
  def write(name: String, lines: List[String]): Try[String] = { written(name) = lines; Success(s"memory:$name") }
}
object FailingSink extends ReportSink {
  def write(name: String, lines: List[String]): Try[String] = Failure(new java.io.IOException("disk full"))
}

class RecordingNotifier extends Notifier { // Guided 3
  val sent                                             = mutable.ListBuffer[String]()
  def notify(subject: String, body: String): Try[Unit] = { sent += subject; Success(()) }
}

class PipelineSpec extends AnyFunSuite with Matchers {
  val cfg = AppConfig(
    YearMonth.of(2026, 11),
    "tx.csv",
    "acc.csv",
    "out",
    0.8,
    RuleSettings(BigDecimal(5000), Set("GAMBLING"), Map(Segment.Standard -> BigDecimal(200)), BigDecimal(15))
  )
  val accounts = List("number,owner,segment,opening", "NW-1001,Amara Okafor,STANDARD,100.00")
  val txs = List(
    "id,date,account,type,category,amount",
    "T1,2026-11-01,NW-1001,DEPOSIT,SALARY,1000",
    "T2,2026-11-02,NW-1001,PAYMENT,GAMBLING,20",
    "T3,2026-11-31,NW-1001,PAYMENT,RENT,5"
  )

  test("a normal run writes three reports and completes") {
    val sink   = new RecordingSink
    val result = new Pipeline(cfg, new FakeSource(Map("tx.csv" -> txs, "acc.csv" -> accounts)), sink).run()
    result shouldBe RunResult.Completed(1, 2)
    sink.written.keySet shouldBe Set("summary.txt", "rejections.csv", "accepted.csv", "summary.json")
    sink.written("summary.json").mkString should include("\"accepted\": 1")
    sink.written("rejections.csv") should contain("rule,T2,\"category GAMBLING is blocked\"")
  }

  test("a missing input file is a failure with exit code 1") {
    val result = new Pipeline(cfg, new FakeSource(Map("acc.csv" -> accounts)), new RecordingSink).run()
    result.exitCode shouldBe 1
  }

  test("too many rejections gives exit code 2, but the reports are still written") {
    val sink   = new RecordingSink
    val strict = cfg.copy(maxRejectionRate = 0.1)
    new Pipeline(strict, new FakeSource(Map("tx.csv" -> txs, "acc.csv" -> accounts)), sink).run().exitCode shouldBe 2
    sink.written should have size 4
  }

  test("a sink that cannot write turns into a failure, not a crash") {
    new Pipeline(cfg, new FakeSource(Map("tx.csv" -> txs, "acc.csv" -> accounts)), FailingSink).run() shouldBe RunResult
      .Failed("disk full")
  }

  test("Guided 3: a strict limit sends exactly one notification; a normal run sends none") {
    val n1 = new RecordingNotifier
    new Pipeline(
      cfg.copy(maxRejectionRate = 0.1),
      new FakeSource(Map("tx.csv" -> txs, "acc.csv" -> accounts)),
      new RecordingSink,
      n1
    ).run()
    n1.sent.toList shouldBe List("txn-processor 2026-11: exit code 2")
    val n2 = new RecordingNotifier
    new Pipeline(cfg, new FakeSource(Map("tx.csv" -> txs, "acc.csv" -> accounts)), new RecordingSink, n2).run()
    n2.sent shouldBe empty
  }
}
