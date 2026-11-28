package txn.app

import java.io.PrintWriter
import java.nio.file.{Files, Paths}
import scala.io.Source
import scala.util.{Try, Using}

/** "Ports": the program talks to the outside world only through these traits, so tests can replace them with fakes. */
trait LineSource { def lines(path: String): Try[List[String]]                }
trait ReportSink { def write(name: String, lines: List[String]): Try[String] }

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
