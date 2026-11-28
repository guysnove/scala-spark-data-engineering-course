package txn.app

import com.typesafe.scalalogging.LazyLogging

object Main extends LazyLogging {
  def main(args: Array[String]): Unit = {
    val t0 = System.nanoTime()
    val result = AppConfig.load() match {
      case Left(reason) => logger.error(reason); RunResult.Failed(reason)
      case Right(cfg) =>
        logger.info(s"starting: period ${cfg.period}, input ${cfg.inputFile}")
        new Pipeline(cfg, FileLineSource, new DirectoryReportSink(cfg.outputDir)).run()
    }
    logger.info(s"finished in ${(System.nanoTime() - t0) / 1000000} ms: $result (exit code ${result.exitCode})")
    if (result.exitCode != 0) sys.exit(result.exitCode)
  }
}
