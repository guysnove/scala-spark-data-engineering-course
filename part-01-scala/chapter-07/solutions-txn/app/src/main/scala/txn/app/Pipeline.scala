package txn.app

import com.typesafe.scalalogging.LazyLogging
import scala.util.{Failure, Success}
import txn.core._

sealed trait RunResult { def exitCode: Int }
object RunResult {
  final case class Completed(accepted: Int, rejected: Int) extends RunResult { val exitCode = 0 }
  final case class TooManyRejections(rate: Double)         extends RunResult { val exitCode = 2 }
  final case class Failed(reason: String)                  extends RunResult { val exitCode = 1 }
}

/** The whole run, with its edges (source, sink) passed in. Error handling architecture:
  *   - format problems and rule violations are DATA: counted, reported, the run continues
  *   - infrastructure problems (missing file, unwritable folder, bad config) are FAILURES: logged, exit code 1
  *   - too many rejections is a QUALITY failure: reports still written, exit code 2
  */
final class Pipeline(cfg: AppConfig, source: LineSource, sink: ReportSink, notifier: Notifier = LogNotifier)
    extends LazyLogging {
  def run(): RunResult = {
    val r = runOnce()
    r match { // Guided 3
      case RunResult.Completed(_, _) => ()
      case other => notifier.notify(s"txn-processor ${cfg.period}: exit code ${other.exitCode}", other.toString)
    }
    r
  }

  private def runOnce(): RunResult = {
    val result = for {
      txLines <- source.lines(cfg.inputFile).toEither.left.map(e => s"cannot read ${cfg.inputFile}: ${e.getMessage}")
      accLines <- source
        .lines(cfg.accountsFile)
        .toEither
        .left
        .map(e => s"cannot read ${cfg.accountsFile}: ${e.getMessage}")
    } yield process(txLines.drop(1), accLines.drop(1).flatMap(Parser.account))
    result.fold(reason => { logger.error(reason); RunResult.Failed(reason) }, identity)
  }

  private def process(lines: List[String], accounts: List[Account]): RunResult = {
    logger.info(s"read ${lines.size} transaction lines and ${accounts.size} accounts for ${cfg.period}")
    val (parseErrors, txs) =
      lines.zipWithIndex.map { case (l, i) => Parser.transaction(i + 2, l) }.partitionMap(identity)
    parseErrors.foreach(e => logger.warn(s"line ${e.line}: ${e.message}"))

    val outcome = Processor.run(accounts, txs, cfg.rules, cfg.period)
    outcome.rejected.foreach(r => logger.debug(s"rejected ${r.transaction.id}: ${r.violation.message}"))
    logger.info(
      s"accepted ${outcome.accepted.size}, rejected ${outcome.rejected.size}, overdraft fees ${outcome.fees.size}"
    )

    val written = for {
      a <- sink.write("summary.txt", Reports.summary(cfg, lines.size, parseErrors, accounts, outcome))
      b <- sink.write("rejections.csv", Reports.errors(parseErrors, outcome))
      c <- sink.write("accepted.csv", Reports.accepted(outcome))
      d <- sink.write("summary.json", JsonReport.summary(cfg, accounts, outcome).split("\n").toList) // Independent C
    } yield List(a, b, c, d)

    written match {
      case Failure(e) => logger.error(s"could not write reports: ${e.getMessage}"); RunResult.Failed(e.getMessage)
      case Success(paths) =>
        paths.foreach(p => logger.info(s"wrote $p"))
        val rate = (parseErrors.size + outcome.rejected.size).toDouble / math.max(lines.size, 1)
        if (rate > cfg.maxRejectionRate) {
          logger.error(f"rejection rate ${rate * 100}%.1f%% is above ${cfg.maxRejectionRate * 100}%.1f%%");
          RunResult.TooManyRejections(rate)
        } else RunResult.Completed(outcome.accepted.size, parseErrors.size + outcome.rejected.size)
    }
  }
}
