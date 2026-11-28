package txn.app

import java.io.PrintWriter
import java.nio.file.{Files, Paths}
import scala.io.Source
import scala.util.{Try, Using}

/** "Ports": the program talks to the outside world only through these traits, so tests can replace them with fakes. */
trait LineSource { def lines(path: String): Try[List[String]]                }
trait ReportSink { def write(name: String, lines: List[String]): Try[String] }
trait Notifier   { def notify(subject: String, body: String): Try[Unit]      } // Guided 3

object FileLineSource extends LineSource {
  def lines(path: String): Try[List[String]] = Using(Source.fromFile(path, "UTF-8"))(_.getLines().toList)
}

final class DirectoryReportSink(dir: String) extends ReportSink {
  def write(name: String, lines: List[String]): Try[String] = Try {
    Files.createDirectories(Paths.get(dir))
    val path = Paths.get(dir, name).toString
    Using.resource(new PrintWriter(path, "UTF-8"))(w => lines.foreach(w.println))
    path
  }
}

/** Guided 3: in production, a notification is an ERROR log line (a real system might send an e-mail or a chat message).
  */
object LogNotifier extends Notifier with com.typesafe.scalalogging.LazyLogging {
  def notify(subject: String, body: String): Try[Unit] = Try(logger.error(s"NOTIFY $subject: $body"))
}
